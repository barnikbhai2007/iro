package com.wizardingcraft.spell.effect;

import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTarget;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.Monster;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

/** Tomfoolery: a wave of confetti. Monsters it washes over shrink, put on a paper hat and hop about. */
public final class TomfoolerySpell implements SpellEffect.Tap {
    private static final double REACH = 9.0;
    private static final double HALF_ANGLE = Math.toRadians(34.0);
    /** How fast the confetti flies, in blocks per tick. */
    private static final double SPREAD = 1.0;
    private static final int SILLY_TICKS = 120;

    private static final SoundMix PARTY = SoundMix.of(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 0.9F, 1.4F)
            .and(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.9F, 1.3F)
            .and(SoundEvents.ENTITY_WITCH_CELEBRATE, 0.7F, 1.5F)
            .and(SoundEvents.BLOCK_NOTE_BLOCK_BANJO.value(), 1.0F, 1.6F);
    private static final SoundMix SHRINK = SoundMix.of(SoundEvents.ENTITY_PUFFER_FISH_BLOW_OUT, 1.2F, 1.2F)
            .and(SoundEvents.ENTITY_CHICKEN_EGG, 1.0F, 1.4F)
            .and(SoundEvents.BLOCK_NOTE_BLOCK_XYLOPHONE.value(), 0.8F, 1.5F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        Vec3d tip = cast.from();
        for (LivingEntity target : SpellTargeting.findInCone(cast.caster(), tip, cast.aim(), REACH, HALF_ANGLE,
                creature -> isTooSerious(cast, creature))) {
            SpellTimers.after(cast.world(), (int) (target.getPos().distanceTo(tip) / SPREAD), () -> cheerUp(cast, target));
        }
        PARTY.playOn(cast.caster());
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.CONFETTI, VfxPoint.wandOf(cast.caster()))
                .target(cast.ahead(REACH)).colorsOf(cast.spell()).intensity((float) REACH).ticks(10).build());
        return SpellCastResult.SUCCESS;
    }

    /** Monsters, and practice dummies, which have seen worse. */
    private static boolean isTooSerious(SpellCastContext cast, LivingEntity creature) {
        return (creature instanceof Monster && !SpellTargeting.isUnyielding(creature) || creature instanceof SpellTarget)
                && SpellTargeting.canHarm(cast.caster(), creature);
    }

    private static void cheerUp(SpellCastContext cast, LivingEntity target) {
        if (!target.isAlive() || target.getWorld() != cast.world()) {
            return;
        }
        SpellTarget.tell(target, cast.spell(), cast.caster());
        if (!target.addStatusEffect(new StatusEffectInstance(ModStatusEffects.TOMFOOLERY, SILLY_TICKS, 0, false, false, true), cast.caster())) {
            return;
        }
        target.stopRiding();
        SHRINK.playOn(target);
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.BURST, target.getBoundingBox().getCenter())
                .colorsOf(cast.spell()).intensity(target.getHeight() * 0.55F).ticks(12).build());
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.PARTY_HAT, VfxPoint.on(target, target.getHeight()))
                .colorsOf(cast.spell()).effectId(SpellVfx.lastingId(target, VfxType.PARTY_HAT)).ticks(SILLY_TICKS).build());
    }
}
