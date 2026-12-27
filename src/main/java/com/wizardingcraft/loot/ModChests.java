package com.wizardingcraft.loot;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;

/** What is in the chests of the Skerry. */
public final class ModChests {
    public static final RegistryKey<LootTable> BOOKSHOP = key("bookshop");
    public static final RegistryKey<LootTable> ACADEMY = key("academy");
    public static final RegistryKey<LootTable> COTTAGE = key("cottage");
    public static final RegistryKey<LootTable> GNARLWOOD = key("gnarlwood");

    private ModChests() {
    }

    private static RegistryKey<LootTable> key(String name) {
        return RegistryKey.of(RegistryKeys.LOOT_TABLE, WizardingCraft.id("chests/" + name));
    }
}
