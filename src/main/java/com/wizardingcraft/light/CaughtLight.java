package com.wizardingcraft.light;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/** The light of some lamps, and where it belongs. */
public record CaughtLight(RegistryKey<World> world, List<BlockPos> lamps) {
    public static final Codec<CaughtLight> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryKey.createCodec(RegistryKeys.WORLD).fieldOf("world").forGetter(CaughtLight::world),
            BlockPos.CODEC.listOf().fieldOf("lamps").forGetter(CaughtLight::lamps)).apply(instance, CaughtLight::new));
    public static final PacketCodec<ByteBuf, CaughtLight> PACKET_CODEC = PacketCodec.tuple(
            RegistryKey.createPacketCodec(RegistryKeys.WORLD), CaughtLight::world,
            BlockPos.PACKET_CODEC.collect(PacketCodecs.toList()), CaughtLight::lamps, CaughtLight::new);

    public CaughtLight {
        lamps = List.copyOf(lamps);
    }
}
