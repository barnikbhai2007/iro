package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client to server: marks a spell as a favourite in the wheel, or takes the mark away. */
public record FavoriteSpellPayload(Identifier spell, boolean favorite) implements CustomPayload {
    public static final Id<FavoriteSpellPayload> ID = new Id<>(WizardingCraft.id("favorite_spell"));
    public static final PacketCodec<RegistryByteBuf, FavoriteSpellPayload> CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, FavoriteSpellPayload::spell,
            PacketCodecs.BOOL, FavoriteSpellPayload::favorite,
            FavoriteSpellPayload::new);

    @Override
    public Id<FavoriteSpellPayload> getId() {
        return ID;
    }
}
