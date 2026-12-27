package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;

/** Groups that data packs can add to. */
public final class ModTags {
    /** Creatures too great to be held still, lifted or killed outright by a spell. */
    public static final TagKey<EntityType<?>> UNYIELDING = TagKey.of(RegistryKeys.ENTITY_TYPE, WizardingCraft.id("unyielding"));
    /** Creatures made of darkness. Lamplight burns them. */
    public static final TagKey<EntityType<?>> LIGHT_SHY = TagKey.of(RegistryKeys.ENTITY_TYPE, WizardingCraft.id("light_shy"));

    private ModTags() {
    }
}
