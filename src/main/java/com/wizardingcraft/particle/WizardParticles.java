package com.wizardingcraft.particle;

import com.wizardingcraft.WizardingCraft;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.ParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** Particle types. The client gives each one its look in {@code WizardingCraftClient}. */
public final class WizardParticles {
    public static final ParticleType<SpellMoteEffect> SPELL_MOTE =
            FabricParticleTypes.complex(SpellMoteEffect.CODEC, SpellMoteEffect.PACKET_CODEC);

    private WizardParticles() {
    }

    public static void register() {
        Registry.register(Registries.PARTICLE_TYPE, WizardingCraft.id("spell_mote"), SPELL_MOTE);
    }
}
