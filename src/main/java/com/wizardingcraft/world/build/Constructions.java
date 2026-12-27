package com.wizardingcraft.world.build;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Queue;

/** Every building that is going up right now. They are built one after another. */
public final class Constructions {
    private static final Queue<Construction> SITES = new ArrayDeque<>();

    private Constructions() {
    }

    public static void registerLifecycle() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Construction site = SITES.peek();
            if (site != null && !site.work()) {
                SITES.remove(site);
            }
        });
        // Whoever closes the game in the middle of it still gets the whole building.
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> finishAll());
    }

    /**
     * Starts to build.
     *
     * @param origin   where the plan's middle goes, on the first layer above the ground
     * @param ticks    how long it takes to go up, if the server is fast enough
     * @param whenDone runs once everything stands
     */
    public static void begin(ServerWorld world, Blueprint plan, BlockPos origin, BlockRotation turn, int ticks,
                             Construction.Watcher watcher, Runnable whenDone) {
        SITES.add(new Construction(world, plan, origin, turn, ticks, watcher, whenDone));
    }

    public static boolean isBusy() {
        return !SITES.isEmpty();
    }

    /** Builds everything that is left at once. */
    public static void finishAll() {
        for (Construction site = SITES.poll(); site != null; site = SITES.poll()) {
            boolean working = true;
            while (working) {
                working = site.work();
            }
        }
    }
}
