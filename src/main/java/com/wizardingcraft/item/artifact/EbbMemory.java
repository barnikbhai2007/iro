package com.wizardingcraft.item.artifact;

import com.wizardingcraft.data.WizardDataManager;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Where every player was over the last five seconds, and how they were. An Ebbglass can only bring back what was written down. */
public final class EbbMemory {
    public static final int TICKS = 100;

    private static final Map<UUID, Deque<Moment>> MEMORIES = new HashMap<>();

    /** One tick in the life of a player. */
    public record Moment(RegistryKey<World> world, Vec3d pos, float yaw, float pitch, float health, float mana, int food) {
        private static Moment of(ServerPlayerEntity player) {
            return new Moment(player.getWorld().getRegistryKey(), player.getPos(), player.getYaw(), player.getPitch(), player.getHealth(),
                    WizardDataManager.get(player).mana(), player.getHungerManager().getFoodLevel());
        }
    }

    private EbbMemory() {
    }

    public static void registerLifecycle() {
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerManager().getPlayerList().forEach(EbbMemory::remember));
        ServerPlayerEvents.AFTER_RESPAWN.register((before, after, alive) -> MEMORIES.remove(after.getUuid()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> server.execute(() -> MEMORIES.remove(handler.getPlayer().getUuid())));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> MEMORIES.clear());
    }

    private static void remember(ServerPlayerEntity player) {
        if (!player.isAlive()) {
            return;
        }
        Deque<Moment> memory = of(player);
        memory.addLast(Moment.of(player));
        if (memory.size() > TICKS) {
            memory.removeFirst();
        }
    }

    /** From the oldest moment to the latest. */
    static Deque<Moment> of(ServerPlayerEntity player) {
        return MEMORIES.computeIfAbsent(player.getUuid(), id -> new ArrayDeque<>());
    }
}
