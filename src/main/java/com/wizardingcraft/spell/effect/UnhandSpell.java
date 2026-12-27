package com.wizardingcraft.spell.effect;

import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.spell.BoltImpact;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Unhand: a quick bolt that knocks whatever its target is holding out of their hand. */
public final class UnhandSpell implements SpellEffect.Tap, BoltImpact {
    private static final double SPEED = 2.8;
    private static final float DAMAGE = 4.0F;
    private static final double KNOCKBACK = 1.3;
    /** Thrown like this over level ground, an item comes to rest about four blocks away. */
    private static final double THROW_SPEED = 0.25;
    private static final double THROW_LIFT = 0.28;
    private static final double THROW_DISTANCE = 4.0;
    private static final int PICKUP_DELAY = 40;

    private static final SoundMix CRACK = SoundMix.of(SoundEvents.ITEM_CROSSBOW_SHOOT, 0.9F, 1.5F)
            .and(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 0.6F, 1.7F)
            .and(SoundEvents.ENTITY_BLAZE_SHOOT, 0.35F, 1.8F);
    private static final SoundMix LAND = SoundMix.of(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.0F, 1.1F)
            .and(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.7F, 1.4F);
    private static final SoundMix DISARM = SoundMix.of(SoundEvents.ITEM_SHIELD_BREAK, 0.6F, 1.5F)
            .and(SoundEvents.ENTITY_ITEM_PICKUP, 0.8F, 0.6F)
            .and(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.8F, 1.3F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        SpellBoltEntity.shoot(cast, SPEED);
        CRACK.playOn(cast.caster());
        return SpellCastResult.SUCCESS;
    }

    @Override
    public void strike(SpellBoltEntity bolt, Entity target) {
        Vec3d flight = bolt.getVelocity().normalize();
        BoltImpact.burst(bolt, target.getPos().add(0.0, target.getHeight() * 0.6, 0.0), 0.9F);
        if (!target.damage(ModDamageTypes.source(ModDamageTypes.BOLT, bolt, bolt.getOwner()), DAMAGE * bolt.power())) {
            return;
        }
        LAND.playOn(target);
        if (target instanceof LivingEntity living) {
            living.takeKnockback(KNOCKBACK * bolt.power(), -flight.x, -flight.z);
            living.velocityModified = true;
            disarm(living, flight);
        }
    }

    /** Throws whatever this creature holds in its main hand four blocks to one side. */
    private static void disarm(LivingEntity target, Vec3d flight) {
        ItemStack held = takeHeld(target);
        if (held.isEmpty()) {
            return;
        }
        ServerWorld world = (ServerWorld) target.getWorld();
        Vec3d side = roomierSide(target, flight);
        Vec3d hand = target.getPos().add(0.0, target.getHeight() * 0.6, 0.0).add(side.multiply(target.getWidth() * 0.5 + 0.15));
        ItemEntity thrown = new ItemEntity(world, hand.x, hand.y, hand.z, held,
                side.x * THROW_SPEED, THROW_LIFT, side.z * THROW_SPEED);
        thrown.setPickupDelay(PICKUP_DELAY);
        world.spawnEntity(thrown);
        DISARM.playAt(world, hand);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SPARKS, hand).target(hand.add(side.multiply(2.0)).add(0.0, 1.2, 0.0))
                .colors(0xFFC94A, 0xFFF3C9).intensity(26.0F).ticks(14).build());
    }

    private static ItemStack takeHeld(LivingEntity target) {
        ItemStack held = target.getMainHandStack();
        if (held.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (target instanceof PlayerEntity player) {
            return player.getInventory().removeStack(player.getInventory().selectedSlot);
        }
        if (target instanceof MobEntity mob && !SpellTargeting.isUnyielding(mob)) {
            mob.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            return held;
        }
        return ItemStack.EMPTY;
    }

    /** Left or right of the bolt, whichever has more room. A coin toss if both do. */
    private static Vec3d roomierSide(LivingEntity target, Vec3d flight) {
        Vec3d right = new Vec3d(-flight.z, 0.0, flight.x);
        right = right.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : right.normalize();
        double toRight = room(target, right);
        double toLeft = room(target, right.negate());
        boolean goRight = toRight == toLeft ? target.getRandom().nextBoolean() : toRight > toLeft;
        return goRight ? right : right.negate();
    }

    private static double room(LivingEntity target, Vec3d side) {
        Vec3d from = target.getEyePos();
        return SpellTargeting.findBlock(target, from, from.add(side.multiply(THROW_DISTANCE)), RaycastContext.FluidHandling.NONE)
                .getPos().distanceTo(from);
    }
}
