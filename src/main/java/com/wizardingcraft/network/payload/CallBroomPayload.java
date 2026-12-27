package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Client to server: the player whistles for their broom. */
public record CallBroomPayload() implements CustomPayload {
    public static final CallBroomPayload INSTANCE = new CallBroomPayload();
    public static final Id<CallBroomPayload> ID = new Id<>(WizardingCraft.id("call_broom"));
    public static final PacketCodec<RegistryByteBuf, CallBroomPayload> CODEC = PacketCodec.unit(INSTANCE);

    @Override
    public Id<CallBroomPayload> getId() {
        return ID;
    }
}
