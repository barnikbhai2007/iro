package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client to server: makes a spell the active one, from the wheel or the quick-cycle key. */
public record SelectSpellPayload(Identifier spell) implements CustomPayload {
    public static final Id<SelectSpellPayload> ID = new Id<>(WizardingCraft.id("select_spell"));
    public static final PacketCodec<RegistryByteBuf, SelectSpellPayload> CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, SelectSpellPayload::spell,
            SelectSpellPayload::new);

    @Override
    public Id<SelectSpellPayload> getId() {
        return ID;
    }
}
