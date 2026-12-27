package com.wizardingcraft.world.realm;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.world.SkerryRealm;
import com.wizardingcraft.world.build.Mason;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.CheckedRandom;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.math.random.RandomSeed;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.SpawnHelper;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.noise.NoiseConfig;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Makes the Skerry: the ground from {@link SkerryTerrain}, and everything that has been built on it from {@link SkerryPlans}. */
public final class SkerryChunkGenerator extends ChunkGenerator {
    public static final MapCodec<SkerryChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
    ).apply(instance, instance.stable(SkerryChunkGenerator::new)));

    private static final int BOTTOM = 0;
    private static final int HEIGHT = 256;
    private static final int DEEPSLATE = 12;
    private static final int SIDE = 16;
    /** From one column to the next. Steeper ground is bare rock. */
    private static final int STEEP = 3;
    private static final int QUIETLY = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    public SkerryChunkGenerator(BiomeSource biomes) {
        super(biomes);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<Chunk> populateNoise(Blender blender, NoiseConfig noise, StructureAccessor structures, Chunk chunk) {
        Heightmap floor = chunk.getHeightmap(Heightmap.Type.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE_WG);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        // One more on each side, to know how steep the ground is.
        int[][] tops = new int[SIDE + 2][SIDE + 2];
        for (int i = 0; i < SIDE + 2; i++) {
            for (int j = 0; j < SIDE + 2; j++) {
                tops[i][j] = SkerryTerrain.top(startX + i - 1, startZ + j - 1);
            }
        }
        for (int i = 0; i < SIDE; i++) {
            for (int j = 0; j < SIDE; j++) {
                int top = tops[i + 1][j + 1];
                int lowest = Math.min(Math.min(tops[i][j + 1], tops[i + 2][j + 1]), Math.min(tops[i + 1][j], tops[i + 1][j + 2]));
                boolean steep = top - lowest >= STEEP;
                for (int y = BOTTOM; y <= Math.max(top, SkerryRealm.SEA); y++) {
                    BlockState state = y > top ? Blocks.WATER.getDefaultState() : ground(startX + i, y, startZ + j, top, steep);
                    chunk.setBlockState(pos.set(i, y, j), state, false);
                    floor.trackUpdate(i, y, j, state);
                    surface.trackUpdate(i, y, j, state);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    private static BlockState ground(int x, int y, int z, int top, boolean steep) {
        if (y == BOTTOM) {
            return Blocks.BEDROCK.getDefaultState();
        }
        int deep = top - y;
        int speck = Mason.speck(x / 2, y, z / 2);
        Block rock = y < DEEPSLATE ? Blocks.DEEPSLATE : y <= SkerryRealm.SEA + 2 && y > SkerryRealm.SEA - 4 && speck < 4 ? Blocks.MOSSY_COBBLESTONE
                : speck < 5 ? Blocks.ANDESITE : speck == 5 ? Blocks.TUFF : Blocks.STONE;
        if (deep > 3 || steep && top > SkerryRealm.SEA - 6) {
            return steep && deep == 0 && top > SkerryRealm.SEA + 4 && speck < 7 ? Blocks.MOSS_BLOCK.getDefaultState() : rock.getDefaultState();
        }
        if (top <= SkerryRealm.SEA + 1) {
            double patch = Mason.swell(x / 9.0, z / 9.0, 61);
            return (patch > 0.35 ? Blocks.GRAVEL : top < SkerryRealm.SEA - 14 && patch < -0.45 ? Blocks.CLAY : Blocks.SAND).getDefaultState();
        }
        if (deep > 0) {
            return Blocks.DIRT.getDefaultState();
        }
        double patch = Mason.swell(x / 6.0, z / 6.0, 21);
        if (SkerryTerrain.besideWoods(x, z) < 0.0) {
            return (patch > 0.35 ? Blocks.PODZOL : patch < -0.4 ? Blocks.MOSS_BLOCK : speck < 3 ? Blocks.COARSE_DIRT : speck == 3 ? Blocks.ROOTED_DIRT : Blocks.GRASS_BLOCK).getDefaultState();
        }
        return (patch > 0.5 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).getDefaultState();
    }

    @Override
    public void buildSurface(ChunkRegion region, StructureAccessor structures, NoiseConfig noise, Chunk chunk) {
        // The ground is finished as soon as it is there.
    }

    @Override
    public void carve(ChunkRegion region, long seed, NoiseConfig noise, BiomeAccess biomes, StructureAccessor structures, Chunk chunk, GenerationStep.Carver step) {
        // There are no caves under this sea.
    }

    @Override
    public void generateFeatures(StructureWorldAccess world, Chunk chunk, StructureAccessor structures) {
        SkerryPlans.Part part = SkerryPlans.in(chunk.getPos());
        boolean[][] built = new boolean[SIDE][SIDE];
        if (part != null) {
            for (SkerryPlans.Placed placed : part.blocks) {
                BlockPos pos = placed.pos();
                built[pos.getX() & SIDE - 1][pos.getZ() & SIDE - 1] |= pos.getY() == SkerryTerrain.top(pos.getX(), pos.getZ());
            }
        }
        plant(world, chunk, built);
        if (part != null) {
            build(world, chunk, part);
        }
    }

    private static void build(StructureWorldAccess world, Chunk chunk, SkerryPlans.Part part) {
        for (SkerryPlans.Placed placed : part.blocks) {
            world.setBlockState(placed.pos(), placed.state(), QUIETLY);
        }
        for (SkerryPlans.Placed placed : part.blocks) {
            BlockPos pos = placed.pos();
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof PlantBlock && !state.canPlaceAt(world, pos)) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), QUIETLY);
            } else if (!state.isOpaqueFullCube(world, pos) && state.getFluidState().isEmpty()) {
                // Railings join up, and columns find out which part of them has a foot, once the chunks around are there.
                chunk.markBlockForPostProcessing(pos);
                if (state.getBlock() instanceof BlockEntityProvider provider && provider.createBlockEntity(pos, state) == null) {
                    // Of the nine blocks of a House door only one knows more than its state.
                    chunk.removeBlockEntity(pos);
                }
            }
        }
        Random random = Random.create(world.getSeed() ^ chunk.getPos().toLong());
        for (SkerryPlans.Chest chest : part.chests) {
            if (world.getBlockEntity(chest.pos()) instanceof LootableContainerBlockEntity) {
                LootableInventory.setLootTable(world, random, chest.pos(), chest.loot());
            }
        }
    }

    /** Grass and flowers on land, seagrass and kelp below, but nothing where the ground has been paved or mown. */
    private static void plant(StructureWorldAccess world, Chunk chunk, boolean[][] built) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int i = 0; i < SIDE; i++) {
            for (int j = 0; j < SIDE; j++) {
                if (built[i][j]) {
                    continue;
                }
                int x = chunk.getPos().getStartX() + i;
                int z = chunk.getPos().getStartZ() + j;
                int top = SkerryTerrain.top(x, z);
                int speck = Mason.speck(x, 5, z);
                BlockState soil = world.getBlockState(pos.set(x, top, z));
                pos.set(x, top + 1, z);
                if (top > SkerryRealm.SEA) {
                    if (soil.isOf(Blocks.GRASS_BLOCK) || soil.isOf(Blocks.MOSS_BLOCK) || soil.isOf(Blocks.PODZOL)) {
                        Block plant = landPlant(soil, x, z, speck);
                        if (plant != null) {
                            world.setBlockState(pos, plant.getDefaultState(), QUIETLY);
                        }
                    }
                } else if (top < SkerryRealm.SEA - 2 && (soil.isOf(Blocks.SAND) || soil.isOf(Blocks.GRAVEL) || soil.isOf(Blocks.CLAY))) {
                    if (Mason.swell(x / 8.0, z / 8.0, 71) > 0.5 && speck < 5) {
                        int height = Math.min(SkerryRealm.SEA - top - 2, 4 + speck * 2);
                        for (int up = 1; up < height; up++) {
                            world.setBlockState(pos.set(x, top + up, z), Blocks.KELP_PLANT.getDefaultState(), QUIETLY);
                        }
                        if (height > 1) {
                            world.setBlockState(pos.set(x, top + height, z), Blocks.KELP.getDefaultState(), QUIETLY);
                        }
                    } else if (speck < 4) {
                        world.setBlockState(pos, Blocks.SEAGRASS.getDefaultState(), QUIETLY);
                    }
                }
            }
        }
    }

    private static Block landPlant(BlockState soil, int x, int z, int speck) {
        if (SkerryTerrain.besideWoods(x, z) < 0.0) {
            return speck < 4 ? Blocks.FERN : speck == 4 && soil.isOf(Blocks.PODZOL) ? Blocks.BROWN_MUSHROOM : speck == 5 ? Blocks.SHORT_GRASS : speck == 6 ? Blocks.MOSS_CARPET : null;
        }
        if (Mason.swell(x / 5.0, z / 5.0, 33) > 0.15 && speck < 8) {
            return ModBlocks.HEATHER;
        }
        return speck < 5 ? Blocks.SHORT_GRASS : speck == 5 ? Blocks.OXEYE_DAISY : null;
    }

    @Override
    public void populateEntities(ChunkRegion region) {
        SkerryPlans.Part part = SkerryPlans.in(region.getCenterPos());
        if (part != null) {
            part.residents.forEach(resident -> resident.moveIn(region));
        }
        // And whatever roams about here.
        ChunkPos pos = region.getCenterPos();
        ChunkRandom random = new ChunkRandom(new CheckedRandom(RandomSeed.getSeed()));
        random.setPopulationSeed(region.getSeed(), pos.getStartX(), pos.getStartZ());
        SpawnHelper.populateEntities(region, region.getBiome(pos.getStartPos().withY(region.getTopY() - 1)), pos, random);
    }

    @Override
    public int getHeight(int x, int z, Heightmap.Type heightmap, HeightLimitView world, NoiseConfig noise) {
        int top = SkerryTerrain.top(x, z);
        boolean seesWater = heightmap.getBlockPredicate().test(Blocks.WATER.getDefaultState());
        return (seesWater ? Math.max(top, SkerryRealm.SEA) : top) + 1;
    }

    @Override
    public VerticalBlockSample getColumnSample(int x, int z, HeightLimitView world, NoiseConfig noise) {
        int top = SkerryTerrain.top(x, z);
        BlockState[] column = new BlockState[Math.max(top, SkerryRealm.SEA) + 1];
        for (int y = 0; y < column.length; y++) {
            column[y] = y > top ? Blocks.WATER.getDefaultState() : ground(x, y, z, top, false);
        }
        return new VerticalBlockSample(BOTTOM, column);
    }

    @Override
    public void getDebugHudText(List<String> text, NoiseConfig noise, BlockPos pos) {
        text.add("Skerry ground: " + SkerryTerrain.top(pos.getX(), pos.getZ()));
    }

    @Override
    public int getWorldHeight() {
        return HEIGHT;
    }

    @Override
    public int getSeaLevel() {
        return SkerryRealm.SEA + 1;
    }

    @Override
    public int getMinimumY() {
        return BOTTOM;
    }
}
