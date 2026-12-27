package com.wizardingcraft.travel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * One pool in the travel network.
 *
 * @param pool    centre of the water, where travellers step in
 * @param arrival dry block beside the pool, where they step out
 * @param facing  yaw to face on arrival, in degrees
 */
public record Tidewell(UUID id, String name, RegistryKey<World> dimension, BlockPos pool, BlockPos arrival, float facing) {
    public static final Codec<Tidewell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.INT_STREAM_CODEC.fieldOf("id").forGetter(Tidewell::id),
            Codec.STRING.fieldOf("name").forGetter(Tidewell::name),
            World.CODEC.fieldOf("dimension").forGetter(Tidewell::dimension),
            BlockPos.CODEC.fieldOf("pool").forGetter(Tidewell::pool),
            BlockPos.CODEC.fieldOf("arrival").forGetter(Tidewell::arrival),
            Codec.FLOAT.fieldOf("facing").forGetter(Tidewell::facing)
    ).apply(instance, Tidewell::new));

    public Vec3d arrivalPos() {
        return Vec3d.ofBottomCenter(arrival);
    }
}
