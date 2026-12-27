package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.showcase.CinematicMood;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

import java.util.Optional;

/** Server to client: the sky is held for a shot, or goes its own way again. */
public record SkyMoodPayload(Optional<CinematicMood> mood) implements CustomPayload {
    public static final Id<SkyMoodPayload> ID = new Id<>(WizardingCraft.id("sky_mood"));
    public static final PacketCodec<RegistryByteBuf, SkyMoodPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.optional(CinematicMood.PACKET_CODEC), SkyMoodPayload::mood, SkyMoodPayload::new);

    @Override
    public Id<SkyMoodPayload> getId() {
        return ID;
    }
}
