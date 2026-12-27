package com.wizardingcraft.spell.effect;

import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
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
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

/** Stonestill: bands of runes close around the target and hold it still. Too great a creature shrugs them off. */
public final class StonestillSpell implements SpellEffect.Tap, BoltImpact {
    private static final double SPEED = 2.4;
    private static final int STILL_TICKS = 100;

    private static final SoundMix CAST = SoundMix.of(SoundEvents.ENTITY_ILLUSIONER_CAST_SPELL, 0.7F, 1.2F)
            .and(SoundEvents.BLOCK_DEEPSLATE_HIT, 0.9F, 0.7F)
            .and(SoundEvents.ENTITY_BREEZE_SHOOT, 0.4F, 1.4F);
    private static final SoundMix CLOSE = SoundMix.of(SoundEvents.BLOCK_GRINDSTONE_USE, 0.7F, 0.6F)
            .and(SoundEvents.BLOCK_DEEPSLATE_BRICKS_PLACE, 1.0F, 0.5F)
            .and(SoundEvents.BLOCK_BEACON_DEACTIVATE, 0.5F, 1.6F)
            .and(SoundEvents.BLOCK_IRON_DOOR_CLOSE, 0.5F, 0.6F);
    private static final SoundMix GLANCE = SoundMix.of(SoundEvents.BLOCK_DEEPSLATE_BREAK, 1.0F, 0.8F)
            .and(SoundEvents.ITEM_SHIELD_BLOCK, 0.6F, 0.7F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        SpellBoltEntity.shoot(cast, SPEED);
        CAST.playOn(cast.caster());
        return SpellCastResult.SUCCESS;
    }

    @Override
    public void strike(SpellBoltEntity bolt, Entity target) {
        Vec3d middle = target.getPos().add(0.0, target.getHeight() * 0.5, 0.0);
        if (!(target instanceof LivingEntity living) || SpellTargeting.isUnyielding(target)
                || !living.addStatusEffect(new StatusEffectInstance(ModStatusEffects.STONESTILL, STILL_TICKS, 0, false, false, true), bolt.getOwner())) {
            GLANCE.playAt(bolt.getWorld(), middle);
            BoltImpact.burst(bolt, middle, 0.7F);
            return;
        }
        if (living instanceof MobEntity mob) {
            mob.getNavigation().stop();
            if (bolt.getOwner() instanceof LivingEntity caster && SpellTargeting.canHarm(caster, mob)) {
                mob.setAttacker(caster);
            }
        }
        CLOSE.playOn(living);
        BoltImpact.burst(bolt, middle, 0.6F);
        SpellVfx.broadcast((ServerWorld) living.getWorld(), SpellVfxPayload.builder(VfxType.BANDS, VfxPoint.on(living, 0.0))
                .target(living.getPos().add(0.0, living.getHeight(), 0.0)).colorsOf(bolt.spell())
                .effectId(SpellVfx.lastingId(living, VfxType.BANDS)).intensity(living.getWidth() * 0.5F + 0.28F).ticks(STILL_TICKS).build());
    }
}
