package com.wizardingcraft.travel;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Moves players between tidewells.
 *
 * <p>Stepping into a lit pool calls {@link #enter}, which opens the way for a short while. Travel is
 * refused without it, so the travel packet cannot be used to teleport from anywhere.
 */
public final class TidewellTravelService {
    private static final int OPEN_TICKS = 20 * 30;
    private static final double MAX_DISTANCE_FROM_POOL = 4.0;
    private static final int GLOW = 0xBFD9FF;
    private static final int DEPTHS = 0x4C6FC4;

    private static final Map<UUID, Departure> DEPARTURES = new HashMap<>();

    private record Departure(UUID well, long closesAt) {
    }

    private TidewellTravelService() {
    }

    public static void registerLifecycle() {
        // This event can fire on a network thread, so the change is handed to the server thread.
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                server.execute(() -> DEPARTURES.remove(handler.getPlayer().getUuid())));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> DEPARTURES.clear());
    }

    /** Records that a player stepped into a lit pool. Also adds the pool to their travel chart. */
    public static void enter(ServerPlayerEntity player, Tidewell well) {
        WizardDataManager.update(player, data -> data.withTidewell(well.id()));
        DEPARTURES.put(player.getUuid(), new Departure(well.id(), player.getWorld().getTime() + OPEN_TICKS));
    }

    /** Sends a player to a well they know, if they are standing at an open one. */
    public static void travel(ServerPlayerEntity player, UUID destinationId) {
        TidewellNetwork network = TidewellNetwork.get(player.server);
        if (!isAtOpenWell(player, network)) {
            refuse(player, "too_far");
            return;
        }

        Tidewell destination = network.find(destinationId).orElse(null);
        if (destination == null || !WizardDataManager.get(player).knownTidewells().contains(destinationId)) {
            refuse(player, "unknown");
            return;
        }
        ServerWorld world = player.server.getWorld(destination.dimension());
        if (world == null) {
            refuse(player, "unreachable");
            return;
        }

        DEPARTURES.remove(player.getUuid());
        splash(player.getServerWorld(), player.getPos());
        Vec3d arrival = destination.arrivalPos();
        player.stopRiding();
        player.teleport(world, arrival.x, arrival.y, arrival.z, destination.facing(), 0.0F);
        player.fallDistance = 0.0F;
        splash(world, arrival);
    }

    private static boolean isAtOpenWell(ServerPlayerEntity player, TidewellNetwork network) {
        Departure departure = DEPARTURES.get(player.getUuid());
        if (departure == null || !player.isAlive() || player.getWorld().getTime() > departure.closesAt()) {
            return false;
        }
        return network.find(departure.well())
                .filter(well -> well.dimension().equals(player.getWorld().getRegistryKey()))
                .filter(well -> well.pool().toCenterPos().isInRange(player.getPos(), MAX_DISTANCE_FROM_POOL))
                .isPresent();
    }

    private static void refuse(ServerPlayerEntity player, String reason) {
        player.sendMessage(Text.translatable("travel.wizardingcraft.refused." + reason).formatted(Formatting.GRAY), true);
    }

    private static void splash(ServerWorld world, Vec3d pos) {
        world.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, SoundCategory.PLAYERS, 0.7F, 1.3F);
        world.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 1.0F, 0.7F);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.HELIX, pos).colors(GLOW, DEPTHS).intensity(0.9F).ticks(18).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHOCKWAVE, pos).colors(GLOW, DEPTHS).intensity(3.5F).ticks(12).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.LIGHT, pos.add(0.0, 1.0, 0.0)).colors(GLOW, DEPTHS).ticks(24).build());
    }
}
