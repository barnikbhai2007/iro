package com.wizardingcraft.spell.effect;

import com.wizardingcraft.block.RimeIceBlock;
import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.BoltImpact;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Rimebind: locks whoever it hits in clear ice, and lays a frozen path over water it crosses. */
public final class RimebindSpell implements SpellEffect.Tap, BoltImpact.Trailing {
    private static final double SPEED = 2.1;
    private static final int HELD_TICKS = 80;
    /** For blazes and other things that cannot stand the cold. */
    private static final float SCALD = 10.0F;
    private static final int PATH_RADIUS = 1;
    private static final int SPLASH_RADIUS = 2;
    /** How far below the bolt water still freezes. */
    private static final int CHILL_DEPTH = 3;

    private static final SoundMix CAST = SoundMix.of(SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 0.9F, 1.3F)
            .and(SoundEvents.BLOCK_POWDER_SNOW_BREAK, 1.2F, 1.4F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.8F, 1.6F);
    private static final SoundMix LOCK = SoundMix.of(SoundEvents.BLOCK_GLASS_PLACE, 1.4F, 0.6F)
            .and(SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 1.2F, 0.7F)
            .and(SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, 1.2F, 0.8F);
    private static final SoundMix GLANCE = SoundMix.of(SoundEvents.BLOCK_GLASS_BREAK, 1.0F, 1.3F)
            .and(SoundEvents.BLOCK_POWDER_SNOW_HIT, 1.0F, 0.9F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        SpellBoltEntity.shoot(cast, SPEED);
        CAST.playOn(cast.caster());
        return SpellCastResult.SUCCESS;
    }

    @Override
    public void strike(SpellBoltEntity bolt, Entity target) {
        ServerWorld world = (ServerWorld) bolt.getWorld();
        Vec3d middle = target.getBoundingBox().getCenter();
        BoltImpact.burst(bolt, middle, 0.8F);
        creep(world, target.getPos(), 1.6F, bolt);
        if (target.isOnFire()) {
            target.extinguishWithSound();
        }
        if (target.getType().isIn(EntityTypeTags.FREEZE_HURTS_EXTRA_TYPES)) {
            target.damage(ModDamageTypes.source(ModDamageTypes.BOLT, bolt, bolt.getOwner()), SCALD * bolt.power());
        }
        if (!(target instanceof LivingEntity living) || !living.isAlive() || SpellTargeting.isUnyielding(target)
                || !living.addStatusEffect(new StatusEffectInstance(ModStatusEffects.RIMEBOUND, HELD_TICKS, 0, false, false, true), bolt.getOwner())) {
            GLANCE.playAt(world, middle);
            return;
        }
        if (living instanceof MobEntity mob) {
            mob.getNavigation().stop();
            if (bolt.getOwner() instanceof LivingEntity caster && SpellTargeting.canHarm(caster, mob)) {
                mob.setAttacker(caster);
            }
        }
        LOCK.playOn(living);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.ICE, VfxPoint.on(living, 0.0))
                .target(living.getPos().add(0.0, living.getHeight(), 0.0)).colorsOf(bolt.spell())
                .effectId(SpellVfx.lastingId(living, VfxType.ICE)).intensity(living.getWidth() * 0.5F + 0.22F).ticks(HELD_TICKS).build());
    }

    @Override
    public void splash(SpellBoltEntity bolt, BlockHitResult hit) {
        ServerWorld world = (ServerWorld) bolt.getWorld();
        Vec3d at = BoltImpact.beside(hit, 0.15);
        GLANCE.playAt(world, at);
        BoltImpact.burst(bolt, at, 0.65F);
        creep(world, at, 1.8F, bolt);
        freeze(bolt, BlockPos.ofFloored(at), SPLASH_RADIUS);
    }

    @Override
    public void pass(SpellBoltEntity bolt, Vec3d from, Vec3d to) {
        int steps = Math.max(1, (int) Math.ceil(from.distanceTo(to)));
        for (int step = 1; step <= steps; step++) {
            BlockPos below = BlockPos.ofFloored(from.lerp(to, (double) step / steps));
            for (int down = 0; down <= CHILL_DEPTH; down++) {
                if (freeze(bolt, below.down(down), PATH_RADIUS)) {
                    break;
                }
            }
        }
    }

    /** @return whether there was open water at that very spot */
    private static boolean freeze(SpellBoltEntity bolt, BlockPos middle, int radius) {
        ServerWorld world = (ServerWorld) bolt.getWorld();
        PlayerEntity caster = bolt.getOwner() instanceof PlayerEntity player ? player : null;
        boolean isWater = RimeIceBlock.canFreeze(world, middle);
        int frozen = 0;
        for (BlockPos pos : BlockPos.iterate(middle.add(-radius, 0, -radius), middle.add(radius, 0, radius))) {
            if (pos.getSquaredDistance(middle) <= radius * radius + 0.5 && RimeIceBlock.canFreeze(world, pos)
                    && (caster == null || SpellTargeting.mayChange(caster, pos))) {
                RimeIceBlock.freeze(world, pos.toImmutable());
                frozen++;
            }
        }
        if (frozen > 0) {
            creep(world, Vec3d.ofCenter(middle).add(0.0, 0.55, 0.0), radius + 0.9F, bolt);
        }
        return isWater;
    }

    private static void creep(ServerWorld world, Vec3d at, float radius, SpellBoltEntity bolt) {
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.FROST, at)
                .colorsOf(bolt.spell()).intensity(radius).ticks(50).build());
    }
}
