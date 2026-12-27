package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Uuids;

import java.util.UUID;

/** Client to server: the tidewell picked on the travel chart. */
public record TidewellTravelPayload(UUID destination) implements CustomPayload {
    public static final Id<TidewellTravelPayload> ID = new Id<>(WizardingCraft.id("tidewell_travel"));
    public static final PacketCodec<RegistryByteBuf, TidewellTravelPayload> CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, TidewellTravelPayload::destination,
            TidewellTravelPayload::new);

    @Override
    public Id<TidewellTravelPayload> getId() {
        return ID;
    }
}
