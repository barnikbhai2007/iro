package com.wizardingcraft.effect;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCatalog;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

import java.util.List;

/** Small, silly and harmless: whoever has it shrinks, hops about and forgets who they were chasing. */
public class TomfooleryEffect extends StatusEffect {
    private static final Identifier MODIFIER = WizardingCraft.id("effect.tomfoolery");
    /** On average, ticks between one hop and the next. */
    private static final int HOP_TICKS = 7;
    private static final double HOP_REACH = 0.22;
    private static final double HOP_HEIGHT = 0.36;
    private static final List<MemoryModuleType<?>> GRUDGES = List.of(
            MemoryModuleType.ATTACK_TARGET, MemoryModuleType.ANGRY_AT, MemoryModuleType.UNIVERSAL_ANGER, MemoryModuleType.ROAR_TARGET);

    private static final SoundMix BOING = SoundMix.of(SoundEvents.ENTITY_SLIME_JUMP_SMALL, 0.35F, 1.5F)
            .and(SoundEvents.BLOCK_NOTE_BLOCK_FLUTE.value(), 0.25F, 1.4F);

    public TomfooleryEffect() {
        super(StatusEffectCategory.HARMFUL, SpellCatalog.TOMFOOLERY.primaryColor());
        addAttributeModifier(EntityAttributes.GENERIC_SCALE, MODIFIER, -0.5, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(EntityAttributes.GENERIC_ATTACK_DAMAGE, MODIFIER, -1.0, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (entity instanceof MobEntity mob) {
            forgive(mob);
            if (mob.isOnGround() && mob.getRandom().nextInt(HOP_TICKS) == 0) {
                hop(mob);
            }
        }
        return true;
    }

    private static void forgive(MobEntity mob) {
        mob.setTarget(null);
        mob.setAttacker(null);
        mob.getNavigation().stop();
        Brain<?> brain = mob.getBrain();
        for (MemoryModuleType<?> grudge : GRUDGES) {
            if (brain.hasMemoryModule(grudge)) {
                brain.forget(grudge);
            }
        }
        if (mob instanceof Angerable angry && angry.hasAngerTime()) {
            angry.stopAnger();
        }
        if (mob instanceof CreeperEntity creeper) {
            creeper.setFuseSpeed(-1);
        }
    }

    private static void hop(MobEntity mob) {
        Random random = mob.getRandom();
        float way = random.nextFloat() * 360.0F;
        double angle = Math.toRadians(way);
        mob.setVelocity(-Math.sin(angle) * HOP_REACH, HOP_HEIGHT * (0.7 + 0.6 * random.nextDouble()), Math.cos(angle) * HOP_REACH);
        mob.velocityDirty = true;
        mob.setYaw(way);
        mob.setBodyYaw(way);
        mob.setHeadYaw(way + (random.nextFloat() - 0.5F) * 60.0F);
        BOING.playAt(mob.getWorld(), mob.getPos(), 0.8F + 0.5F * random.nextFloat());
    }
}
