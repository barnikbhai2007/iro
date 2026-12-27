package com.wizardingcraft.effect;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.entity.attribute.EntityAttributeModifier.Operation;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/** Caught in a Netcaster's net: too heavy to run or jump in, but both hands are free. */
public final class NettedEffect extends StatusEffect {
    private static final int CORD = 0x46D2C2;

    public NettedEffect() {
        super(StatusEffectCategory.HARMFUL, CORD);
        addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED, WizardingCraft.id("netted_speed"), -0.85, Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(EntityAttributes.GENERIC_JUMP_STRENGTH, WizardingCraft.id("netted_jump"), -1.0, Operation.ADD_MULTIPLIED_TOTAL);
    }
}
