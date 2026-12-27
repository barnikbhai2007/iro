package com.wizardingcraft.effect;

import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;

import java.util.List;

/** Makes a creature forget whom it was after. */
public final class Grudges {
    private static final List<MemoryModuleType<?>> GRUDGES = List.of(
            MemoryModuleType.ATTACK_TARGET, MemoryModuleType.ANGRY_AT, MemoryModuleType.UNIVERSAL_ANGER, MemoryModuleType.ROAR_TARGET);

    private Grudges() {
    }

    public static void forget(MobEntity mob) {
        mob.setTarget(null);
        mob.setAttacker(null);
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
}
