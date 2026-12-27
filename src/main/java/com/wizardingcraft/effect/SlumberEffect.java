package com.wizardingcraft.effect;

import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;

/** Lullwater: fast asleep on the spot, chin on the chest. */
public class SlumberEffect extends RestraintEffect {
    private static final int BREATH_TICKS = 34;
    private static final SoundMix SNORE = SoundMix.of(SoundEvents.ENTITY_FOX_SLEEP, 0.7F, 0.8F);

    public SlumberEffect() {
        super(Brew.LULLWATER.color(), ParticleTypes.WHITE_ASH);
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (entity instanceof MobEntity mob) {
            Grudges.forget(mob);
            mob.setPitch(42.0F);
        }
        if (entity.getWorld() instanceof ServerWorld world && (entity.age + entity.getId()) % BREATH_TICKS == 0) {
            SNORE.playOn(entity);
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SLUMBER, VfxPoint.on(entity, entity.getHeight() + 0.1))
                    .colors(Brew.LULLWATER.shine(), Brew.LULLWATER.color()).ticks(BREATH_TICKS).build());
        }
        return super.applyUpdateEffect(entity, amplifier);
    }
}
