package com.wizardingcraft.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.house.House;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.LootTables;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.state.property.Property;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Whatever the mod registers has to come with its pictures, models, name, drops and tool. */
public final class ResourceTests implements FabricGameTest {
    private static final String ASSETS = "assets/wizardingcraft/";
    private static final List<TagKey<Block>> TOOLS = List.of(BlockTags.PICKAXE_MINEABLE, BlockTags.AXE_MINEABLE,
            BlockTags.SHOVEL_MINEABLE, BlockTags.HOE_MINEABLE);

    private final JsonObject names = json(ASSETS + "lang/en_us.json");

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyBlockIsComplete(TestContext context) {
        List<String> faults = new ArrayList<>();
        for (Block block : ours(Registries.BLOCK)) {
            String name = Registries.BLOCK.getId(block).getPath();
            if (!names.has(block.getTranslationKey())) {
                faults.add(name + " has no name");
            }
            if (exists("blockstates/" + name + ".json")) {
                faults.addAll(statesWithoutModel(block, json(ASSETS + "blockstates/" + name + ".json")));
            } else {
                faults.add(name + " has no blockstate file");
            }
            boolean dropsNothing = block.getLootTableKey().equals(LootTables.EMPTY);
            if (!dropsNothing && context.getWorld().getServer().getReloadableRegistries().getLootTable(block.getLootTableKey()) == LootTable.EMPTY) {
                faults.add(name + " drops nothing");
            }
            if (block.getDefaultState().isToolRequired() && TOOLS.stream().noneMatch(block.getDefaultState()::isIn)) {
                faults.add(name + " needs a tool, but no tool fits it");
            }
        }
        report(context, faults);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyItemAndCreatureIsComplete(TestContext context) {
        List<String> faults = new ArrayList<>();
        for (Item item : ours(Registries.ITEM)) {
            String name = Registries.ITEM.getId(item).getPath();
            if (!names.has(item.getTranslationKey())) {
                faults.add(name + " has no name");
            }
            if (!exists("models/item/" + name + ".json")) {
                faults.add(name + " has no item model");
            }
        }
        for (EntityType<?> type : ours(Registries.ENTITY_TYPE)) {
            if (type.isSummonable() && !names.has(type.getTranslationKey())) {
                faults.add(EntityType.getId(type).getPath() + " has no name");
            }
        }
        report(context, faults);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everySpellAndHouseHasItsSigns(TestContext context) {
        List<String> faults = new ArrayList<>();
        for (SpellDefinition spell : SpellCatalog.all()) {
            need(faults, "textures/gui/sprites/sigil/" + spell.id().getPath() + ".png");
            if (!names.has(spell.id().toTranslationKey("spell"))) {
                faults.add(spell.id().getPath() + " has no name");
            }
        }
        for (House house : House.values()) {
            for (String place : List.of("gui/sprites/crest/%s", "gui/sprites/crest_small/%s", "entity/%s_banner", "entity/%s_banner_pole")) {
                need(faults, "textures/" + place.formatted(house.asString()) + ".png");
            }
            if (!names.has("house.wizardingcraft." + house.asString())) {
                faults.add(house + " has no name");
            }
        }
        report(context, faults);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyModelFindsItsPicturesAndParents(TestContext context) {
        List<String> faults = new ArrayList<>();
        for (String file : files("models", ".json")) {
            JsonObject model = json(file);
            if (model.has("parent")) {
                ours(model.get("parent").getAsString()).ifPresent(id -> need(faults, "models/" + id + ".json"));
            }
            if (model.has("textures")) {
                for (JsonElement texture : model.getAsJsonObject("textures").asMap().values()) {
                    if (!texture.getAsString().startsWith("#")) {
                        ours(texture.getAsString()).ifPresent(id -> need(faults, "textures/" + id + ".png"));
                    }
                }
            }
        }
        for (String file : files("geometry", ".json")) {
            String name = file.substring(file.lastIndexOf('/') + 1).replace(".json", "");
            need(faults, "textures/entity/" + name + ".png");
        }
        report(context, faults);
    }

    /** Every state has to match exactly one variant. Files made of several parts are allowed to match any number. */
    private static List<String> statesWithoutModel(Block block, JsonObject file) {
        if (!file.has("variants")) {
            return file.has("multipart") ? List.of() : List.of(block + " has neither variants nor parts");
        }
        List<String> faults = new ArrayList<>();
        for (JsonElement variant : file.getAsJsonObject("variants").asMap().values()) {
            for (JsonElement choice : variant.isJsonArray() ? variant.getAsJsonArray().asList() : List.of(variant)) {
                ours(choice.getAsJsonObject().get("model").getAsString()).ifPresent(id -> need(faults, "models/" + id + ".json"));
            }
        }
        for (BlockState state : block.getStateManager().getStates()) {
            long matches = file.getAsJsonObject("variants").keySet().stream().filter(key -> matches(state, key)).count();
            if (matches != 1) {
                faults.add(state + " matches " + matches + " variants");
            }
        }
        return faults;
    }

    private static boolean matches(BlockState state, String key) {
        if (key.isEmpty()) {
            return true;
        }
        for (String condition : key.split(",")) {
            String[] pair = condition.split("=");
            Property<?> property = state.getBlock().getStateManager().getProperty(pair[0]);
            if (property == null || !valueName(state, property).equals(pair[1])) {
                return false;
            }
        }
        return true;
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.name(state.get(property));
    }

    private static <T> List<T> ours(Registry<T> registry) {
        Predicate<T> own = entry -> registry.getId(entry).getNamespace().equals(WizardingCraft.MOD_ID);
        return registry.stream().filter(own).toList();
    }

    /** The path of an id, if it belongs to this mod. */
    private static Optional<String> ours(String id) {
        Identifier parsed = Identifier.of(id);
        return parsed.getNamespace().equals(WizardingCraft.MOD_ID) ? Optional.of(parsed.getPath()) : Optional.empty();
    }

    private static void need(List<String> faults, String file) {
        if (!exists(file)) {
            faults.add(file + " is missing");
        }
    }

    private static boolean exists(String file) {
        return find(ASSETS + file).isPresent();
    }

    private static Optional<Path> find(String file) {
        return FabricLoader.getInstance().getModContainer(WizardingCraft.MOD_ID).flatMap(mod -> mod.findPath(file));
    }

    private static List<String> files(String folder, String ending) {
        Path root = find(ASSETS + folder).orElseThrow();
        try (Stream<Path> all = Files.walk(root)) {
            return all.filter(path -> path.toString().endsWith(ending))
                    .map(path -> ASSETS + folder + "/" + root.relativize(path).toString().replace('\\', '/')).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static JsonObject json(String file) {
        try {
            return JsonParser.parseString(Files.readString(find(file).orElseThrow())).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void report(TestContext context, List<String> faults) {
        if (faults.isEmpty()) {
            context.complete();
        } else {
            context.throwGameTestException(faults.size() + " faults: " + String.join("; ", faults.subList(0, Math.min(8, faults.size()))));
        }
    }
}
