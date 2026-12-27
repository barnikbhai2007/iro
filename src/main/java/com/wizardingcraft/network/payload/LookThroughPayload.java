package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;

/** Server to client: put your eye to the telescope at this place. */
public record LookThroughPayload(BlockPos telescope) implements CustomPayload {
    public static final Id<LookThroughPayload> ID = new Id<>(WizardingCraft.id("look_through"));
    public static final PacketCodec<RegistryByteBuf, LookThroughPayload> CODEC =
            PacketCodec.tuple(BlockPos.PACKET_CODEC, LookThroughPayload::telescope, LookThroughPayload::new);

    @Override
    public Id<LookThroughPayload> getId() {
        return ID;
    }
}
