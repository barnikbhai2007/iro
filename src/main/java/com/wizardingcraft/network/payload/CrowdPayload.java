package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.galeball.GaleballField;
import com.wizardingcraft.house.House;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

import java.util.Optional;

/**
 * Server to client: who sits in the stands of a field, and what they do.
 *
 * @param cheering the House that has something to cheer about, if there is one
 * @param ticks    for how long it cheers
 * @param leaving  whether the match is over and everybody goes home
 */
public record CrowdPayload(GaleballField field, House home, House away, Optional<House> cheering, int ticks, boolean leaving)
        implements CustomPayload {
    public static final Id<CrowdPayload> ID = new Id<>(WizardingCraft.id("crowd"));
    public static final PacketCodec<RegistryByteBuf, CrowdPayload> CODEC = PacketCodec.tuple(
            GaleballField.PACKET_CODEC, CrowdPayload::field,
            House.PACKET_CODEC, CrowdPayload::home,
            House.PACKET_CODEC, CrowdPayload::away,
            PacketCodecs.optional(House.PACKET_CODEC), CrowdPayload::cheering,
            PacketCodecs.VAR_INT, CrowdPayload::ticks,
            PacketCodecs.BOOL, CrowdPayload::leaving,
            CrowdPayload::new);

    @Override
    public Id<CrowdPayload> getId() {
        return ID;
    }
}
