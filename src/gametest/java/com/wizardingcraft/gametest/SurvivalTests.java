package com.wizardingcraft.gametest;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.advancement.Deed;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModCriteria;
import com.wizardingcraft.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.advancement.Advancement;
import net.minecraft.advancement.AdvancementDisplay;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeManager;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.recipe.ShapelessRecipe;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** That everything can be made or found without creative mode, and that advancements notice. */
public class SurvivalTests implements FabricGameTest {
    /** Dropped, found or bought. Everything else is brewed or has a recipe. */
    private static final Set<Item> NOT_MADE = Set.of(ModItems.GLIM, ModItems.LESSON_PAGE, ModItems.SALTWYRM_FANG, ModBlocks.HEATHER.asItem());

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everythingCanBeMade(TestContext context) {
        DynamicRegistryManager registries = context.getWorld().getRegistryManager();
        Set<Item> made = new HashSet<>(NOT_MADE);
        made.addAll(ModItems.BREWS.values());
        ourRecipes(context).forEach(recipe -> made.add(recipe.value().getResult(registries).getItem()));
        List<String> missing = Registries.ITEM.stream().filter(item -> ours(Registries.ITEM.getId(item)) && !made.contains(item) && !(item instanceof SpawnEggItem))
                .map(Item::toString).toList();
        ResourceTests.report(context, missing);
    }

    /** Lays every recipe out on a crafting table, and looks what comes out. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyRecipeWorksAndNoneIsInTheWayOfAnother(TestContext context) {
        ServerWorld world = context.getWorld();
        List<String> faults = new ArrayList<>();
        List<RecipeEntry<?>> recipes = ourRecipes(context);
        int files = ResourceTests.files("data/wizardingcraft/recipe", ".json").size();
        if (recipes.size() != files) {
            faults.add(files + " files, but " + recipes.size() + " recipes");
        }
        for (RecipeEntry<?> entry : recipes) {
            Recipe<?> recipe = entry.value();
            if (recipe.getIngredients().stream().anyMatch(ingredient -> ingredient != Ingredient.EMPTY && ingredient.getMatchingStacks().length == 0)) {
                faults.add(entry.id() + " asks for something that does not exist");
                continue;
            }
            List<ItemStack> laidOut = recipe.getIngredients().stream().map(ingredient -> ingredient.isEmpty() ? ItemStack.EMPTY : ingredient.getMatchingStacks()[0]).toList();
            CraftingRecipeInput input = switch (recipe) {
                case ShapedRecipe shaped -> CraftingRecipeInput.create(shaped.getWidth(), shaped.getHeight(), laidOut);
                case ShapelessRecipe ignored -> CraftingRecipeInput.create(laidOut.size(), 1, laidOut);
                default -> CraftingRecipeInput.EMPTY;
            };
            if (input.isEmpty()) {
                continue;
            }
            List<Identifier> matches = world.getRecipeManager().getAllMatches(RecipeType.CRAFTING, input, world).stream().map(RecipeEntry::id).toList();
            if (!matches.equals(List.of(entry.id()))) {
                faults.add(entry.id() + " gives " + matches);
            }
        }
        ResourceTests.report(context, faults);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyAdvancementIsThereAndHasItsWords(TestContext context) {
        List<String> faults = new ArrayList<>();
        List<AdvancementEntry> advancements = context.getWorld().getServer().getAdvancementLoader().getAdvancements().stream().filter(entry -> ours(entry.id())).toList();
        int files = ResourceTests.files("data/wizardingcraft/advancement", ".json").size();
        if (advancements.size() != files) {
            faults.add(files + " files, but " + advancements.size() + " advancements");
        }
        Set<String> words = ResourceTests.json("assets/wizardingcraft/lang/en_us.json").keySet();
        RecipeManager recipes = context.getWorld().getRecipeManager();
        for (AdvancementEntry entry : advancements) {
            Advancement advancement = entry.value();
            advancement.display().ifPresent(display -> keys(display).stream().filter(key -> !words.contains(key)).forEach(key -> faults.add(key + " has no words")));
            advancement.rewards().recipes().stream().filter(recipe -> recipes.get(recipe).isEmpty()).forEach(recipe -> faults.add(entry.id() + " unlocks no recipe"));
        }
        ResourceTests.report(context, faults);
    }

    private static List<String> keys(AdvancementDisplay display) {
        return List.of(((TranslatableTextContent) display.getTitle().getContent()).getKey(), ((TranslatableTextContent) display.getDescription().getContent()).getKey());
    }

    /** Whoever has done everything there is to do has every advancement that asks for a deed. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyDeedCounts(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        List<AdvancementEntry> waiting = context.getWorld().getServer().getAdvancementLoader().getAdvancements().stream()
                .filter(entry -> ours(entry.id()) && entry.value().criteria().values().stream().anyMatch(criterion -> criterion.trigger() == ModCriteria.DEED)).toList();
        context.assertTrue(waiting.size() == Deed.values().length, "every deed has an advancement");
        context.assertTrue(waiting.stream().noneMatch(entry -> player.getAdvancementTracker().getProgress(entry).isDone()), "nothing is done yet");
        for (Deed deed : Deed.values()) {
            deed.by(player);
        }
        List<String> left = waiting.stream().filter(entry -> !player.getAdvancementTracker().getProgress(entry).isDone()).map(entry -> entry.id().toString()).toList();
        TestPlayers.leave(player);
        ResourceTests.report(context, left);
    }

    private static List<RecipeEntry<?>> ourRecipes(TestContext context) {
        return context.getWorld().getRecipeManager().values().stream().filter(recipe -> ours(recipe.id())).toList();
    }

    private static boolean ours(Identifier id) {
        return id.getNamespace().equals(WizardingCraft.MOD_ID);
    }
}
