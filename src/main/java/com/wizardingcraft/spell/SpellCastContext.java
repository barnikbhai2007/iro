package com.wizardingcraft.spell;

import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/**
 * A cast the server has already approved.
 *
 * @param aim         unit vector the caster is aiming along
 * @param chargeTicks how long the spell was held, within the spell's own limit
 * @param focusStack  the wand in use, whose item is {@code focus}
 */
public record SpellCastContext(
        ServerPlayerEntity caster,
        SpellDefinition spell,
        Vec3d aim,
        int chargeTicks,
        ItemStack focusStack,
        SpellFocus focus) {

    public ServerWorld world() {
        return caster.getServerWorld();
    }

    public float power() {
        return focus.powerMultiplier(focusStack, spell);
    }

    public float velocity() {
        return focus.velocityMultiplier(focusStack);
    }
}
