package com.wizardingcraft.network;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.util.math.Vec3d;

/** Packet codecs for vanilla types that do not come with one. */
public final class WizardPacketCodecs {
    public static final PacketCodec<PacketByteBuf, Vec3d> VEC3D =
            PacketCodec.ofStatic(PacketByteBuf::writeVec3d, PacketByteBuf::readVec3d);

    private WizardPacketCodecs() {
    }
}
