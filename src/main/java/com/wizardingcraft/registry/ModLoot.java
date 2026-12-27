package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.loot.RandomLessonLootFunction;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.LootFunctionType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;

import java.util.Map;

/** Where the wider world hides the academy's lost pages: in wrecks, ruins and old libraries. */
public final class ModLoot {
    public static final LootFunctionType<RandomLessonLootFunction> RANDOM_LESSON = Registry.register(Registries.LOOT_FUNCTION_TYPE,
            WizardingCraft.id("random_lesson"), new LootFunctionType<>(RandomLessonLootFunction.CODEC));

    /** How likely one chest of each kind is to hold a page. */
    private static final Map<RegistryKey<LootTable>, Float> PAGES = Map.of(
            LootTables.SHIPWRECK_MAP_CHEST, 0.5F,
            LootTables.SHIPWRECK_TREASURE_CHEST, 0.35F,
            LootTables.UNDERWATER_RUIN_SMALL_CHEST, 0.25F,
            LootTables.UNDERWATER_RUIN_BIG_CHEST, 0.5F,
            LootTables.BURIED_TREASURE_CHEST, 0.6F,
            LootTables.VILLAGE_CARTOGRAPHER_CHEST, 0.3F,
            LootTables.SIMPLE_DUNGEON_CHEST, 0.3F,
            LootTables.STRONGHOLD_LIBRARY_CHEST, 0.75F,
            LootTables.WOODLAND_MANSION_CHEST, 0.5F,
            LootTables.ANCIENT_CITY_CHEST, 0.5F);
    /** The only place outside the academy that kept what should have been burned. */
    private static final RegistryKey<LootTable> FORBIDDEN_SHELF = LootTables.ANCIENT_CITY_CHEST;

    private ModLoot() {
    }

    public static void register() {
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            Float chance = PAGES.get(key);
            if (chance != null && source.isBuiltin()) {
                table.pool(LootPool.builder()
                        .conditionally(RandomChanceLootCondition.builder(chance))
                        .with(ItemEntry.builder(ModItems.LESSON_PAGE).apply(RandomLessonLootFunction.builder(key.equals(FORBIDDEN_SHELF)))));
            }
        });
    }
}
