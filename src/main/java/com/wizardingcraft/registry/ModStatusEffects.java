package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.effect.StonestillEffect;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;

/** Conditions that spells and brews put on a creature. */
public final class ModStatusEffects {
    public static final RegistryEntry<StatusEffect> STONESTILL = register("stonestill", new StonestillEffect());

    private ModStatusEffects() {
    }

    /** Loads this class, so everything above exists before the registries are frozen. */
    public static void register() {
        WizardingCraft.LOGGER.debug("Registered {} and all other status effects", STONESTILL.getIdAsString());
    }

    private static RegistryEntry<StatusEffect> register(String name, StatusEffect effect) {
        return Registry.registerReference(Registries.STATUS_EFFECT, WizardingCraft.id(name), effect);
    }
}
