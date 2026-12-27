package com.wizardingcraft.effect;

import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;

/** Calmwater Philtre: whoever breathes it has no quarrel with anybody. New quarrels are refused by {@code LivingEntityMixin}. */
public class CalmEffect extends StatusEffect {
    private static final int HEART_EVERY = 22;

    public CalmEffect() {
        super(StatusEffectCategory.NEUTRAL, Brew.CALMWATER_PHILTRE.color());
    }

    public static boolean soothes(LivingEntity entity) {
        return entity.hasStatusEffect(ModStatusEffects.CALM);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (entity instanceof MobEntity mob) {
            Grudges.forget(mob);
        }
        if (entity.getWorld() instanceof ServerWorld world && (entity.age + entity.getId()) % HEART_EVERY == 0) {
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.HEARTS, VfxPoint.on(entity, entity.getHeight() * 0.8))
                    .colors(Brew.CALMWATER_PHILTRE.color(), Brew.CALMWATER_PHILTRE.shine()).intensity(3.0F).ticks(14).build());
        }
        return true;
    }
}
