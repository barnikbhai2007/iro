package com.wizardingcraft.effect;

import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.SpellCatalog;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;

/**
 * Still as stone: no walking, no jumping, no attacking. Creatures stop thinking too, which is done by
 * {@code LivingEntityMixin}. Gravity still applies.
 */
public class StonestillEffect extends StatusEffect {
    /** Movement that is left each tick, so that somebody caught in mid-stride stops at once but not dead. */
    private static final double SLIDE = 0.3;

    public StonestillEffect() {
        // The rune bands show it better than the usual swirls would.
        super(StatusEffectCategory.HARMFUL, SpellCatalog.STONESTILL.primaryColor(), ParticleTypes.WHITE_ASH);
    }

    public static boolean holds(LivingEntity entity) {
        return entity.hasStatusEffect(ModStatusEffects.STONESTILL);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        Vec3d velocity = entity.getVelocity();
        entity.setVelocity(velocity.x * SLIDE, entity.hasNoGravity() ? velocity.y * SLIDE : Math.min(velocity.y, 0.0), velocity.z * SLIDE);
        if (entity instanceof CreeperEntity creeper) {
            creeper.setFuseSpeed(-1);
        }
        return true;
    }

    /** Players are moved by their own game, so what they do with their hands is stopped here, on both sides. */
    public static void registerRestraints() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> restrain(player));
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> restrain(player));
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> restrain(player));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> restrain(player));
        UseItemCallback.EVENT.register((player, world, hand) ->
                new TypedActionResult<>(restrain(player), player.getStackInHand(hand)));
    }

    private static ActionResult restrain(PlayerEntity player) {
        return holds(player) && !player.isSpectator() ? ActionResult.FAIL : ActionResult.PASS;
    }
}
