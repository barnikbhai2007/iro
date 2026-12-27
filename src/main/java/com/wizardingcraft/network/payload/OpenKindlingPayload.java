package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server to client: the Kindling Lantern has questions for you. */
public record OpenKindlingPayload() implements CustomPayload {
    public static final Id<OpenKindlingPayload> ID = new Id<>(WizardingCraft.id("open_kindling"));
    public static final PacketCodec<RegistryByteBuf, OpenKindlingPayload> CODEC = PacketCodec.unit(new OpenKindlingPayload());

    @Override
    public Id<OpenKindlingPayload> getId() {
        return ID;
    }
}
