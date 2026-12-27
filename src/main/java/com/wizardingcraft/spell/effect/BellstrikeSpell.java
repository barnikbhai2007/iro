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
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;

/** Bellstrike: a bell tolls where it lands, and whoever stood there sees stars. */
public final class BellstrikeSpell implements SpellEffect.Tap, BoltImpact {
    private static final double SPEED = 2.2;
    private static final float DAMAGE = 7.0F;
    private static final double KNOCKBACK = 1.1;
    private static final double LIFT = 0.38;
    private static final int DAZED_TICKS = 70;

    private static final SoundMix SWING = SoundMix.of(SoundEvents.ENTITY_BREEZE_SHOOT, 0.7F, 0.8F)
            .and(SoundEvents.BLOCK_BELL_RESONATE, 0.7F, 1.6F)
            .and(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 0.9F, 0.7F);
    private static final SoundMix TOLL = SoundMix.of(SoundEvents.BLOCK_BELL_USE, 2.2F, 0.75F)
            .and(SoundEvents.BLOCK_BELL_USE, 1.2F, 1.5F)
            .and(SoundEvents.BLOCK_ANVIL_LAND, 0.25F, 1.3F)
            .and(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 0.18F, 1.7F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        SpellBoltEntity.shoot(cast, SPEED);
        SWING.playOn(cast.caster());
        return SpellCastResult.SUCCESS;
    }

    @Override
    public void strike(SpellBoltEntity bolt, Entity target) {
        Vec3d middle = target.getPos().add(0.0, target.getHeight() * 0.55, 0.0);
        toll(bolt, middle, 1.0F);
        Vec3d flight = bolt.getVelocity().normalize();
        if (!target.damage(ModDamageTypes.source(ModDamageTypes.BOLT, bolt, bolt.getOwner()), DAMAGE * bolt.power())
                || !(target instanceof LivingEntity living)) {
            return;
        }
        living.takeKnockback(KNOCKBACK * bolt.power(), -flight.x, -flight.z);
        if (!SpellTargeting.isUnyielding(living)) {
            living.addVelocity(0.0, LIFT, 0.0);
        }
        living.velocityModified = true;
        living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, DAZED_TICKS, 3), bolt.getOwner());
        living.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, DAZED_TICKS, 1), bolt.getOwner());
        if (living.isAlive()) {
            SpellVfx.broadcast((ServerWorld) living.getWorld(), SpellVfxPayload
                    .builder(VfxType.STARS, VfxPoint.on(living, living.getHeight() + 0.3)).colors(0xFFD84D, 0xFFF6C8)
                    .effectId(SpellVfx.lastingId(living, VfxType.STARS)).intensity(living.getWidth() * 0.5F + 0.3F).ticks(DAZED_TICKS).build());
        }
    }

    @Override
    public void splash(SpellBoltEntity bolt, BlockHitResult hit) {
        toll(bolt, hit.getPos().add(Vec3d.of(hit.getSide().getVector()).multiply(0.35)), 0.7F);
    }

    private static void toll(SpellBoltEntity bolt, Vec3d at, float size) {
        TOLL.playAt(bolt.getWorld(), at);
        SpellVfx.broadcast((ServerWorld) bolt.getWorld(), SpellVfxPayload.builder(VfxType.TOLL, at)
                .target(at.subtract(bolt.getVelocity())).colorsOf(bolt.spell()).intensity(size * bolt.brilliance()).ticks(24).build());
        SpellVfx.broadcast((ServerWorld) bolt.getWorld(), SpellVfxPayload.builder(VfxType.SHAKE, at)
                .intensity(0.3F * size).ticks(9).build());
    }
}
