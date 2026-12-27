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

    public SpellCastContext aimedAlong(Vec3d newAim) {
        return new SpellCastContext(caster, spell, newAim, chargeTicks, focusStack, focus);
    }

    public SpellCastContext chargedFor(int ticks) {
        return new SpellCastContext(caster, spell, aim, ticks, focusStack, focus);
    }

    public ServerWorld world() {
        return caster.getServerWorld();
    }

    /** The point spells are aimed from: the caster's eyes. */
    public Vec3d from() {
        return caster.getEyePos();
    }

    /** A point this many blocks along the caster's aim. */
    public Vec3d ahead(double blocks) {
        return from().add(aim.multiply(blocks));
    }

    public float power() {
        return focus.powerMultiplier(focusStack, spell);
    }

    public float velocity() {
        return focus.velocityMultiplier(focusStack);
    }

    public float brilliance() {
        return focus.brilliance(focusStack);
    }
}
