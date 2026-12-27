package com.wizardingcraft.spell;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;

import java.util.ArrayList;
import java.util.List;

/** Things that happen a moment after a spell is cast: a flame reaching its target, the next note of a chime. */
public final class SpellTimers {
    private static final List<Timer> TIMERS = new ArrayList<>();

    private static final class Timer {
        private final Runnable action;
        private int ticksLeft;

        private Timer(int ticks, Runnable action) {
            this.ticksLeft = ticks;
            this.action = action;
        }
    }

    private SpellTimers() {
    }

    public static void registerLifecycle() {
        ServerTickEvents.END_SERVER_TICK.register(SpellTimers::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> TIMERS.clear());
    }

    /** Runs something later, or now if there is nothing to wait for. Forgotten when the server stops. */
    public static void after(ServerWorld world, int ticks, Runnable action) {
        if (ticks <= 0) {
            action.run();
        } else if (world.getServer().isRunning()) {
            TIMERS.add(new Timer(ticks, action));
        }
    }

    private static void tick(MinecraftServer server) {
        if (TIMERS.isEmpty() || !server.getTickManager().shouldTick()) {
            return;
        }
        // An action may start another timer, so the list must not be walked while they run.
        List<Timer> due = new ArrayList<>();
        TIMERS.removeIf(timer -> {
            if (--timer.ticksLeft > 0) {
                return false;
            }
            due.add(timer);
            return true;
        });
        due.forEach(timer -> timer.action.run());
    }
}
