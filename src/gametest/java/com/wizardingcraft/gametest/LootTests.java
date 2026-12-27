package com.wizardingcraft.gametest;

import com.wizardingcraft.item.LessonPageItem;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/** What the world's chests hold for a wizard who has nobody to teach them. */
public final class LootTests implements FabricGameTest {
    private static final int CHESTS = 600;

    /** Every spell that the pages in many chests of one kind teach. */
    private static Set<SpellDefinition> lessonsIn(TestContext context, RegistryKey<LootTable> chest) {
        ServerWorld world = context.getWorld();
        LootTable table = world.getServer().getReloadableRegistries().getLootTable(chest);
        LootContextParameterSet where = new LootContextParameterSet.Builder(world)
                .add(LootContextParameters.ORIGIN, context.getAbsolutePos(BlockPos.ORIGIN).toCenterPos())
                .build(LootContextTypes.CHEST);
        Set<SpellDefinition> lessons = new HashSet<>();
        for (int i = 0; i < CHESTS; i++) {
            for (ItemStack stack : table.generateLoot(where, i)) {
                if (stack.isOf(ModItems.LESSON_PAGE)) {
                    lessons.add(LessonPageItem.lessonOf(stack).orElseThrow(() -> new AssertionError("A blank page in " + chest.getValue())));
                }
            }
        }
        return lessons;
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oldLibrariesTeachWhatNobodyStartsWith(TestContext context) {
        Set<SpellDefinition> expected = SpellCatalog.all().stream()
                .filter(spell -> !spell.starter() && !spell.forbidden())
                .collect(Collectors.toSet());
        Set<SpellDefinition> found = lessonsIn(context, LootTables.STRONGHOLD_LIBRARY_CHEST);
        context.assertTrue(found.equals(expected), "a stronghold's library should teach " + expected + ", not " + found);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void forbiddenPagesLieOnlyInAncientCities(TestContext context) {
        context.assertTrue(lessonsIn(context, LootTables.ANCIENT_CITY_CHEST).contains(SpellCatalog.ECLIPSE_LANCE),
                "an ancient city should hide the Eclipse Lance");
        context.assertFalse(lessonsIn(context, LootTables.SHIPWRECK_MAP_CHEST).contains(SpellCatalog.ECLIPSE_LANCE),
                "a shipwreck should not hold a forbidden page");
        context.complete();
    }
}
