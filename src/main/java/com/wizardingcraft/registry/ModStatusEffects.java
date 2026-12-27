package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.effect.BleedingEffect;
import com.wizardingcraft.effect.RestraintEffect;
import com.wizardingcraft.effect.TomfooleryEffect;
import com.wizardingcraft.spell.SpellCatalog;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;

/** Conditions that spells and brews put on a creature. */
public final class ModStatusEffects {
    public static final RegistryEntry<StatusEffect> STONESTILL = register("stonestill", new RestraintEffect(SpellCatalog.STONESTILL, ParticleTypes.WHITE_ASH));
    public static final RegistryEntry<StatusEffect> RIMEBOUND = register("rimebound", new RestraintEffect(SpellCatalog.RIMEBIND, ParticleTypes.SNOWFLAKE));
    public static final RegistryEntry<StatusEffect> TOMFOOLERY = register("tomfoolery", new TomfooleryEffect());
    public static final RegistryEntry<StatusEffect> BLEEDING = register("bleeding", new BleedingEffect());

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
