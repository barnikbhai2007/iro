package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.network.WizardPacketCodecs;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.Vec3d;

/** Client to server: lets go of the spell being held. The server has kept the time itself. */
public record ReleaseSpellPayload(Vec3d aim) implements CustomPayload {
    public static final Id<ReleaseSpellPayload> ID = new Id<>(WizardingCraft.id("release_spell"));
    public static final PacketCodec<RegistryByteBuf, ReleaseSpellPayload> CODEC = PacketCodec.tuple(
            WizardPacketCodecs.VEC3D, ReleaseSpellPayload::aim,
            ReleaseSpellPayload::new);

    @Override
    public Id<ReleaseSpellPayload> getId() {
        return ID;
    }
}
