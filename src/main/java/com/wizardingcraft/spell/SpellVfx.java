package com.wizardingcraft.spell;

import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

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
        for (ServerPlayerEntity viewer : PlayerLookup.around(world, effect.origin().pos(), VIEW_RANGE)) {
            send(viewer, effect);
        }
    }

    public static void send(ServerPlayerEntity viewer, SpellVfxPayload effect) {
        if (ServerPlayNetworking.canSend(viewer, SpellVfxPayload.ID)) {
            ServerPlayNetworking.send(viewer, effect);
        }
    }
}
