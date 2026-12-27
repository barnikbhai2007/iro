package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.entity.Entity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/**
 * Client to server: the player closes a hand around a ball, or around the one that somebody else carries.
 *
 * @param entityId the ball or its carrier
 */
public record ReachPayload(int entityId) implements CustomPayload {
    public static final Id<ReachPayload> ID = new Id<>(WizardingCraft.id("reach"));
    public static final PacketCodec<RegistryByteBuf, ReachPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ReachPayload::entityId,
            ReachPayload::new);

    public static ReachPayload of(Entity entity) {
        return new ReachPayload(entity.getId());
    }

    @Override
    public Id<ReachPayload> getId() {
        return ID;
    }
}
