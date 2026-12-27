package com.wizardingcraft.client.vfx;

import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;

import java.util.ArrayList;
import java.util.List;

/**
 * Plays the effects the server asks for. Particle effects run here tick by tick. Shake, flash and
 * light are handed to the class that owns each of them.
 */
public final class SpellVfxDirector {
    /** Far more than any duel needs. It stops a flood of packets from stalling the client. */
    private static final int MAX_RUNNING = 128;

    private static final List<Running> RUNNING = new ArrayList<>();

    private SpellVfxDirector() {
    }

    public static void play(SpellVfxPayload effect) {
        ClientWorld world = MinecraftClient.getInstance().world;
        if (world == null) {
            return;
        }
        switch (effect.type()) {
            case SHAKE -> CameraShake.start(effect.origin(), effect.intensity(), effect.durationTicks());
            case FLASH -> ScreenFlash.start(effect.primaryColor(), effect.intensity(), effect.durationTicks());
            case LIGHT -> TransientLights.start(world, effect);
            default -> run(effect);
        }
    }

    public static void tick(ClientWorld world) {
        RUNNING.removeIf(running -> {
            VfxEmitters.emit(world, running.effect, running.age, running.isLasting());
            running.age++;
            return running.age >= running.endsAt;
        });
    }

    public static void reset() {
        RUNNING.clear();
    }

    private static void run(SpellVfxPayload effect) {
        if (effect.effectId() != 0) {
            for (Running running : RUNNING) {
                if (running.effect.effectId() == effect.effectId()) {
                    running.extend(effect);
                    return;
                }
            }
        }
        if (RUNNING.size() < MAX_RUNNING) {
            RUNNING.add(new Running(effect));
        }
    }

    private static final class Running {
        private SpellVfxPayload effect;
        private int age;
        private int endsAt;

        private Running(SpellVfxPayload effect) {
            this.effect = effect;
            this.endsAt = effect.durationTicks();
        }

        /** Keeps the age, so a beam that is refreshed every few ticks spins on without jumping. */
        private void extend(SpellVfxPayload replacement) {
            this.effect = replacement;
            this.endsAt = age + replacement.durationTicks();
        }

        private boolean isLasting() {
            return effect.effectId() != 0;
        }
    }
}
