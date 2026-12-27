package com.wizardingcraft.spell.effect;

import com.wizardingcraft.entity.spell.LanternWhaleEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.HeldSpell;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.sound.SoundEvents;

/** Lantern Whale: mist gathers at the wand, and when it is let go a whale of lamplight breaches out ahead. */
public final class LanternWhaleSpell implements SpellEffect.Charge {
    /** Let go sooner than this share of a full charge and nothing comes of it. */
    private static final float LEAST_CHARGE = 0.25F;

    private static final SoundMix GATHER = SoundMix.of(SoundEvents.BLOCK_CONDUIT_AMBIENT, 0.9F, 1.3F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 0.9F, 0.7F);
    private static final SoundMix SONG = SoundMix.of(SoundEvents.ENTITY_ELDER_GUARDIAN_AMBIENT, 1.6F, 0.55F)
            .and(SoundEvents.ENTITY_DOLPHIN_AMBIENT_WATER, 1.6F, 0.5F)
            .and(SoundEvents.BLOCK_CONDUIT_ACTIVATE, 1.2F, 1.1F)
            .and(SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.8F, 0.7F);

    private static float chargeOf(SpellCastContext cast, int ticks) {
        return Math.min(1.0F, (float) ticks / cast.spell().maxChargeTicks());
    }

    @Override
    public HeldSpell gather(SpellCastContext cast) {
        return new Mist();
    }

    @Override
    public SpellCastResult release(SpellCastContext cast) {
        float charge = chargeOf(cast, cast.chargeTicks());
        if (charge < LEAST_CHARGE) {
            return SpellCastResult.FIZZLE;
        }
        LanternWhaleEntity.call(cast, charge);
        SONG.playOn(cast.caster());
        return SpellCastResult.SUCCESS;
    }

    /** What is seen while it gathers. */
    private static final class Mist implements HeldSpell {
        private static final int RENEW_TICKS = 5;
        private static final int HUM_TICKS = 10;

        @Override
        public boolean tick(SpellCastContext cast, int heldTicks) {
            if (heldTicks % RENEW_TICKS == 1) {
                show(cast, chargeOf(cast, heldTicks), RENEW_TICKS * 2);
            }
            if (heldTicks % HUM_TICKS == 1) {
                GATHER.playAt(cast.world(), cast.from(), 0.8F + 0.6F * chargeOf(cast, heldTicks));
            }
            return true;
        }

        @Override
        public void end(SpellCastContext cast, int heldTicks) {
            show(cast, 0.0F, 1);
        }

        private static void show(SpellCastContext cast, float strength, int ticks) {
            SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.MIST, VfxPoint.wandOf(cast.caster()))
                    .target(cast.ahead(4.0)).colorsOf(cast.spell()).effectId(SpellVfx.lastingId(cast.caster(), VfxType.MIST))
                    .intensity(strength).ticks(ticks).build());
        }
    }
}
