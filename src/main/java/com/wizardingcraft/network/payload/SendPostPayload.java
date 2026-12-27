package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Uuids;

import java.util.UUID;

/** Sends a Post Puffin off with whatever the player holds in their main hand. */
public record SendPostPayload(int puffin, UUID destination) implements CustomPayload {
    public static final Id<SendPostPayload> ID = new Id<>(WizardingCraft.id("send_post"));
    public static final PacketCodec<RegistryByteBuf, SendPostPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, SendPostPayload::puffin,
            Uuids.PACKET_CODEC, SendPostPayload::destination,
            SendPostPayload::new);

    @Override
    public Id<SendPostPayload> getId() {
        return ID;
    }
}
