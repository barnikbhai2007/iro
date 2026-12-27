package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client to server: turns the mouse wheel while holding a spell. Positive steps push away. */
public record ScrollSpellPayload(int steps) implements CustomPayload {
    public static final Id<ScrollSpellPayload> ID = new Id<>(WizardingCraft.id("scroll_spell"));
    public static final PacketCodec<RegistryByteBuf, ScrollSpellPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ScrollSpellPayload::steps,
            ScrollSpellPayload::new);

    @Override
    public Id<ScrollSpellPayload> getId() {
        return ID;
    }
}
