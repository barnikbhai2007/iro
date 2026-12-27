package com.wizardingcraft.travel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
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
    /** How the names of places begin that come in every language. */
    public static final String PLACE = "place.wizardingcraft.";
    public static final Codec<Tidewell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Uuids.INT_STREAM_CODEC.fieldOf("id").forGetter(Tidewell::id),
            Codec.STRING.fieldOf("name").forGetter(Tidewell::name),
            World.CODEC.fieldOf("dimension").forGetter(Tidewell::dimension),
            BlockPos.CODEC.fieldOf("pool").forGetter(Tidewell::pool),
            BlockPos.CODEC.fieldOf("arrival").forGetter(Tidewell::arrival),
            Codec.FLOAT.fieldOf("facing").forGetter(Tidewell::facing)
    ).apply(instance, Tidewell::new));

    /** Wells of the Skerry are named by a key, and all others by what somebody wrote on them. */
    public static Text nameText(String name) {
        return name.startsWith(PLACE) ? Text.translatable(name) : Text.literal(name);
    }

    public Text displayName() {
        return nameText(name);
    }

    public Vec3d arrivalPos() {
        return Vec3d.ofBottomCenter(arrival);
    }
}
