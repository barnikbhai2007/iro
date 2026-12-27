package com.wizardingcraft.effect;

import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.server.world.ServerWorld;

/** A cut that will not close: it hurts a little once a second. Thresher leaves these. */
public class BleedingEffect extends StatusEffect {
    private static final int INTERVAL = 20;
    private static final float DAMAGE = 2.0F;
    private static final int DROPS = 7;

    public BleedingEffect() {
        super(StatusEffectCategory.HARMFUL, SpellCatalog.THRESHER.secondaryColor());
    }

    /** At the end of each second, so that the first one does not come together with the blow itself. */
    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return duration % INTERVAL == 1;
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        entity.damage(ModDamageTypes.of(entity, ModDamageTypes.BLEED), DAMAGE * (amplifier + 1));
        SpellVfx.broadcast((ServerWorld) entity.getWorld(), SpellVfxPayload
                .builder(VfxType.DRIPS, VfxPoint.on(entity, entity.getHeight() * 0.6)).colors(getColor(), SpellCatalog.THRESHER.secondaryColor())
                .intensity(DROPS).ticks(4).build());
        return true;
    }
}
