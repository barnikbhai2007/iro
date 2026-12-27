package com.wizardingcraft.spell.effect;

import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.BoltFlight;
import com.wizardingcraft.spell.BoltImpact;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellCastService;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;

/** Thresher: three crescent blades that cross on their way. The cuts go on bleeding. */
public final class ThresherSpell implements SpellEffect.Tap, BoltImpact {
    private static final double SPEED = 2.1;
    /** A crescent is wide, so it also catches somebody it only brushes. */
    private static final BoltFlight SWATH = new BoltFlight(0.0, 24, 0.85F);
    private static final double[] TILTS = {Math.toRadians(38.0), Math.toRadians(-38.0), Math.toRadians(90.0)};
    private static final int TICKS_BETWEEN = 3;
    private static final float DAMAGE = 6.0F;
    private static final double SHOVE = 0.25;
    private static final int BLEEDING_TICKS = 80;

    private static final SoundMix SWISH = SoundMix.of(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0F, 1.3F)
            .and(SoundEvents.ITEM_TRIDENT_RIPTIDE_1.value(), 0.35F, 1.9F)
            .and(SoundEvents.ENTITY_BREEZE_SHOOT, 0.4F, 1.6F);
    private static final SoundMix SLASH = SoundMix.of(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 0.9F)
            .and(SoundEvents.ENTITY_SHEEP_SHEAR, 0.9F, 0.7F)
            .and(SoundEvents.ITEM_TRIDENT_HIT, 0.5F, 1.4F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        for (int blade = 0; blade < TILTS.length; blade++) {
            float tilt = (float) TILTS[blade];
            float pitch = 1.0F + 0.12F * blade;
            SpellTimers.after(cast.world(), blade * TICKS_BETWEEN, () -> {
                // The later ones follow wherever the caster is looking by then.
                if (SpellCastService.canStillCast(cast)) {
                    SpellBoltEntity.shoot(cast, cast.caster().getRotationVector(), SPEED, tilt);
                    SWISH.playAt(cast.world(), cast.from(), pitch);
                }
            });
        }
        return SpellCastResult.SUCCESS;
    }

    @Override
    public BoltFlight flight() {
        return SWATH;
    }

    @Override
    public void strike(SpellBoltEntity bolt, Entity target) {
        Vec3d middle = target.getBoundingBox().getCenter();
        Vec3d flight = bolt.getVelocity().normalize();
        SLASH.playAt(bolt.getWorld(), middle);
        scatterSparks(bolt, middle, flight);
        if (target.damage(ModDamageTypes.source(ModDamageTypes.BOLT, bolt, bolt.getOwner()), DAMAGE * bolt.power())
                && target instanceof LivingEntity living) {
            living.takeKnockback(SHOVE, -flight.x, -flight.z);
            living.addStatusEffect(new StatusEffectInstance(ModStatusEffects.BLEEDING, BLEEDING_TICKS, 0, false, false, true), bolt.getOwner());
        }
    }

    @Override
    public void splash(SpellBoltEntity bolt, BlockHitResult hit) {
        scatterSparks(bolt, BoltImpact.beside(hit, 0.1), Vec3d.of(hit.getSide().getVector()));
    }

    private static void scatterSparks(SpellBoltEntity bolt, Vec3d at, Vec3d way) {
        SpellVfx.broadcast((ServerWorld) bolt.getWorld(), SpellVfxPayload.builder(VfxType.BURST, at)
                .colors(bolt.spell().secondaryColor(), bolt.spell().primaryColor()).intensity(0.55F * bolt.brilliance()).ticks(12).build());
        SpellVfx.broadcast((ServerWorld) bolt.getWorld(), SpellVfxPayload.builder(VfxType.SPARKS, at)
                .target(at.add(way)).colorsOf(bolt.spell()).intensity(12.0F).ticks(3).build());
    }
}
