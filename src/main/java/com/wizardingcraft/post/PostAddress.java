package com.wizardingcraft.post;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wizardingcraft.travel.Tidewell;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.text.Text;
import net.minecraft.util.Uuids;

import java.util.UUID;

/**
 * Where a Post Puffin can go.
 *
 * @param person whether the id is that of a player and not that of a Tidewell
 */
public record PostAddress(boolean person, UUID id, String name) {
    public static final Codec<PostAddress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("person").forGetter(PostAddress::person),
            Uuids.INT_STREAM_CODEC.fieldOf("id").forGetter(PostAddress::id),
            Codec.STRING.fieldOf("name").forGetter(PostAddress::name)
    ).apply(instance, PostAddress::new));
    public static final PacketCodec<RegistryByteBuf, PostAddress> PACKET_CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, PostAddress::person, Uuids.PACKET_CODEC, PostAddress::id, PacketCodecs.STRING, PostAddress::name, PostAddress::new);

    public Text displayName() {
        return person ? Text.literal(name) : Tidewell.nameText(name);
    }
}
