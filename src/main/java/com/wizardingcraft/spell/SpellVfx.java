package com.wizardingcraft.spell;

import com.wizardingcraft.network.payload.FloatingTextPayload;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/** Sends spell visuals to the players close enough to see them. */
public final class SpellVfx {
    private static final double VIEW_RANGE = 96.0;

    private SpellVfx() {
    }

    /** The number of the lasting effect of one kind on one entity. The same pair always has the same number. */
    public static int lastingId(Entity entity, VfxType type) {
        return entity.getId() * VfxType.values().length + type.ordinal() + 1;
    }

    public static void broadcast(ServerWorld world, SpellVfxPayload effect) {
        broadcast(world, effect.origin().pos(), effect);
    }

    public static void broadcast(ServerWorld world, FloatingTextPayload words) {
        broadcast(world, words.pos(), words);
    }

    private static void broadcast(ServerWorld world, Vec3d at, CustomPayload payload) {
        for (ServerPlayerEntity viewer : PlayerLookup.around(world, at, VIEW_RANGE)) {
            send(viewer, payload);
        }
    }

    public static void send(ServerPlayerEntity viewer, CustomPayload payload) {
        if (ServerPlayNetworking.canSend(viewer, payload.getId())) {
            ServerPlayNetworking.send(viewer, payload);
        }
    }
}
