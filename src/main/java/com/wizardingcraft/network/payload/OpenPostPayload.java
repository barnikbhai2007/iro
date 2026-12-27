package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.post.PostAddress;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

import java.util.List;

/** Opens the list of places that a Post Puffin can fly to. */
public record OpenPostPayload(int puffin, List<PostAddress> addresses) implements CustomPayload {
    public static final Id<OpenPostPayload> ID = new Id<>(WizardingCraft.id("open_post"));
    public static final PacketCodec<RegistryByteBuf, OpenPostPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, OpenPostPayload::puffin,
            PostAddress.PACKET_CODEC.collect(PacketCodecs.toList()), OpenPostPayload::addresses,
            OpenPostPayload::new);

    @Override
    public Id<OpenPostPayload> getId() {
        return ID;
    }
}
