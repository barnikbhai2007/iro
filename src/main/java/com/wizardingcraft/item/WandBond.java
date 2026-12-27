package com.wizardingcraft.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Uuids;

import java.util.UUID;

/**
 * Whom a wand chose. It works for anybody, but it remembers.
 *
 * @param wand      this one wand, to tell it from others of the same wood
 * @param owner     the player it was made for
 * @param ownerName that player's name at the time
 */
public record WandBond(UUID wand, UUID owner, String ownerName) {
    public static final Codec<WandBond> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.INT_STREAM_CODEC.fieldOf("wand").forGetter(WandBond::wand),
            Uuids.INT_STREAM_CODEC.fieldOf("owner").forGetter(WandBond::owner),
            Codec.STRING.fieldOf("owner_name").forGetter(WandBond::ownerName)
    ).apply(instance, WandBond::new));

    public static final PacketCodec<ByteBuf, WandBond> PACKET_CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, WandBond::wand,
            Uuids.PACKET_CODEC, WandBond::owner,
            PacketCodecs.STRING, WandBond::ownerName,
            WandBond::new);
}
