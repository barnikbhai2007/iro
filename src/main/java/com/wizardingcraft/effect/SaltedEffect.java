package com.wizardingcraft.effect;

import net.minecraft.particle.ParticleTypes;

/** Crusted in salt from head to foot, after looking a Saltwyrm in the eye for too long. */
public final class SaltedEffect extends RestraintEffect {
    private static final int SALT = 0xF5C6D2;

    public SaltedEffect() {
        super(SALT, ParticleTypes.WHITE_ASH);
    }
}
