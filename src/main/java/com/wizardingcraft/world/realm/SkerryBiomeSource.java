package com.wizardingcraft.world.realm;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeCoords;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;

import java.util.stream.Stream;

/** Bright sea air everywhere, except under the trees of the Gnarlwood. */
public final class SkerryBiomeSource extends BiomeSource {
    public static final MapCodec<SkerryBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Biome.REGISTRY_CODEC.fieldOf("sea").forGetter(source -> source.sea),
            Biome.REGISTRY_CODEC.fieldOf("woods").forGetter(source -> source.woods)
    ).apply(instance, instance.stable(SkerryBiomeSource::new)));

    /** The air changes a little before the first trees. */
    private static final double EDGE = 2.0;

    private final RegistryEntry<Biome> sea;
    private final RegistryEntry<Biome> woods;

    public SkerryBiomeSource(RegistryEntry<Biome> sea, RegistryEntry<Biome> woods) {
        this.sea = sea;
        this.woods = woods;
    }

    @Override
    protected MapCodec<? extends BiomeSource> getCodec() {
        return CODEC;
    }

    @Override
    protected Stream<RegistryEntry<Biome>> biomeStream() {
        return Stream.of(sea, woods);
    }

    @Override
    public RegistryEntry<Biome> getBiome(int x, int y, int z, MultiNoiseUtil.MultiNoiseSampler noise) {
        return SkerryTerrain.besideWoods(BiomeCoords.toBlock(x) + 2.0, BiomeCoords.toBlock(z) + 2.0) < EDGE ? woods : sea;
    }
}
