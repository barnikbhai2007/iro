package com.wizardingcraft.spell.effect;

import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.spell.BoltFlight;
import com.wizardingcraft.spell.BoltImpact;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellCastService;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;

/** Eclipse Lance: the light goes out, a line of darkness crosses the room, and whoever it touches goes out too. */
public final class EclipseLanceSpell implements SpellEffect.Tap, BoltImpact {
    private static final double SPEED = 4.4;
    private static final BoltFlight LINE = new BoltFlight(0.0, 24, 0.35F);
    private static final float DAMAGE = 999.0F;
    private static final float DAMAGE_TO_THE_UNYIELDING = 80.0F;
    /** In the hands of somebody who is not a player it leaves people a chance. */
    private static final float DAMAGE_OF_CREATURES = 18.0F;
    private static final int DIM_TICKS = 34;
    private static final float SUN_ON_WAND = 0.42F;

    private static final SoundMix GATHER = SoundMix.of(SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, 0.9F, 1.5F)
            .and(SoundEvents.BLOCK_PORTAL_TRIGGER, 0.25F, 1.8F)
            .and(SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.0F, 0.5F);
    private static final SoundMix THUNDER = SoundMix.of(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.8F, 1.3F)
            .and(SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 1.2F, 0.8F)
            .and(SoundEvents.ENTITY_WITHER_SHOOT, 0.6F, 0.6F);
    private static final SoundMix SNUFF_OUT = SoundMix.of(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 1.0F, 0.7F)
            .and(SoundEvents.BLOCK_CANDLE_EXTINGUISH, 2.0F, 0.5F)
            .and(SoundEvents.BLOCK_BELL_RESONATE, 1.2F, 0.5F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        ServerPlayerEntity caster = cast.caster();
        int gathering = cast.spell().windupTicks();
        GATHER.playOn(caster);
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.ECLIPSE, VfxPoint.wandOf(caster))
                .target(cast.ahead(4.0)).colorsOf(cast.spell()).intensity(SUN_ON_WAND * cast.brilliance()).ticks(gathering + 3).build());
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.DIM, cast.from())
                .colorsOf(cast.spell()).intensity(0.95F).ticks(DIM_TICKS).build());
        SpellTimers.after(cast.world(), gathering, () -> {
            if (SpellCastService.canStillCast(cast)) {
                SpellBoltEntity.shoot(cast, caster.getRotationVector(), SPEED, 0.0F);
                THUNDER.playOn(caster);
                SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.SHAKE, cast.from()).intensity(0.45F).ticks(10).build());
            }
        });
        return SpellCastResult.SUCCESS;
    }

    @Override
    public BoltFlight flight() {
        return LINE;
    }

    @Override
    public void strike(SpellBoltEntity bolt, Entity target) {
        darken(bolt, target.getBoundingBox().getCenter(), Math.max(0.8F, target.getHeight() * 0.62F));
        float damage = bolt.getOwner() != null && !(bolt.getOwner() instanceof PlayerEntity) ? DAMAGE_OF_CREATURES * bolt.power()
                : SpellTargeting.isUnyielding(target) ? DAMAGE_TO_THE_UNYIELDING * bolt.power() : DAMAGE;
        target.damage(ModDamageTypes.source(ModDamageTypes.ECLIPSE, bolt, bolt.getOwner()), damage);
    }

    @Override
    public void splash(SpellBoltEntity bolt, BlockHitResult hit) {
        darken(bolt, BoltImpact.beside(hit, 0.2), 0.7F);
    }

    private static void darken(SpellBoltEntity bolt, Vec3d at, float size) {
        ServerWorld world = (ServerWorld) bolt.getWorld();
        SNUFF_OUT.playAt(world, at);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.ECLIPSE, at)
                .colorsOf(bolt.spell()).intensity(size * bolt.brilliance()).ticks(20).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHOCKWAVE, at)
                .colors(bolt.spell().primaryColor(), 0xFFD98A).intensity(size * 3.2F).ticks(14).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHAKE, at).intensity(0.6F).ticks(16).build());
    }
}
