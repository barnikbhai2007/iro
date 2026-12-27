package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.network.WizardPacketCodecs;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** Client to server: asks to cast a spell. The server decides whether it happens. */
public record CastSpellPayload(Identifier spell, Vec3d aim, int chargeTicks) implements CustomPayload {
    public static final Id<CastSpellPayload> ID = new Id<>(WizardingCraft.id("cast_spell"));
    public static final PacketCodec<RegistryByteBuf, CastSpellPayload> CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, CastSpellPayload::spell,
            WizardPacketCodecs.VEC3D, CastSpellPayload::aim,
            PacketCodecs.VAR_INT, CastSpellPayload::chargeTicks,
            CastSpellPayload::new);

    @Override
    public Id<CastSpellPayload> getId() {
        return ID;
    }
}
