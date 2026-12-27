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
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Mendlight: heals whoever the caster looks at, or the caster if they sneak or look at nobody. */
public final class MendlightSpell implements SpellEffect.Tap {
    private static final double REACH = 16.0;
    private static final float AIM_ASSIST = 0.4F;
    private static final float HEALING = 6.0F;
    private static final List<RegistryEntry<StatusEffect>> CURED = List.of(StatusEffects.POISON, StatusEffects.WITHER, ModStatusEffects.BLEEDING);
    /** A chord that climbs, as pitches. */
    private static final float[] CHIME = {0.84F, 1.06F, 1.26F, 1.68F};
    private static final int TICKS_PER_NOTE = 3;

    private static final SoundMix WARMTH = SoundMix.of(SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.6F, 1.6F)
            .and(SoundEvents.ENTITY_ALLAY_ITEM_GIVEN, 0.7F, 1.0F);
    private static final SoundMix NOTE = SoundMix.of(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 0.7F, 1.0F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.9F, 1.0F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        LivingEntity patient = findPatient(cast);
        SpellTarget.tell(patient, cast.spell(), cast.caster());
        patient.heal(HEALING * cast.power());
        CURED.forEach(patient::removeStatusEffect);

        WARMTH.playOn(patient);
        for (int note = 0; note < CHIME.length; note++) {
            float pitch = CHIME[note];
            SpellTimers.after(cast.world(), note * TICKS_PER_NOTE, () -> NOTE.playAt(cast.world(), patient.getEyePos(), pitch));
        }
        float radius = patient.getWidth() * 0.5F + 0.45F;
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.HELIX, VfxPoint.on(patient, 0.0))
                .colorsOf(cast.spell()).intensity(radius).ticks(34).build());
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.HEARTS, VfxPoint.on(patient, patient.getHeight() * 0.5))
                .colorsOf(cast.spell()).intensity(9.0F).ticks(20).build());
        if (patient != cast.caster()) {
            Vec3d middle = patient.getBoundingBox().getCenter();
            SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.ARC, VfxPoint.wandOf(cast.caster()))
                    .target(VfxPoint.on(patient, patient.getHeight() * 0.6)).colorsOf(cast.spell())
                    .intensity((float) (0.3 + middle.distanceTo(cast.from()) * 0.08)).ticks(14).build());
        }
        return SpellCastResult.SUCCESS;
    }

    private static LivingEntity findPatient(SpellCastContext cast) {
        if (!cast.caster().isSneaking()) {
            EntityHitResult seen = SpellTargeting.findEntity(cast.caster(), cast.from(), cast.ahead(REACH), AIM_ASSIST, MendlightSpell::canMend);
            if (seen != null) {
                return (LivingEntity) seen.getEntity();
            }
        }
        return cast.caster();
    }

    /** Anybody alive who is not out to get people. */
    private static boolean canMend(Entity entity) {
        return entity instanceof LivingEntity living && living.isAlive() && !(living instanceof Monster);
    }
}
