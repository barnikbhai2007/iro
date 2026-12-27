package com.wizardingcraft.world.build;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.ChunkSection;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Raises one building from the ground up, a few layers in every tick. It never takes more than a small part of a
 * tick, so the server keeps running smoothly however large the building is.
 */
public final class Construction {
    /** The most time this may take in one tick. */
    private static final long MOST_NANOS = 14_000_000L;
    /** How many blocks are placed between two looks at the clock. */
    private static final int BATCH = 64;
    private static final int DEEPEST_FOOTING = 40;
    private static final int SECTION = 16;
    /** Neighbours are told nothing until everything stands. Otherwise half-built walls would fall apart. */
    private static final int QUIETLY = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    /** Something that watches the building grow. */
    @FunctionalInterface
    public interface Watcher {
        /**
         * @param share how much of the building stands, from 0 to 1
         * @param layer the height, in the world, that is being built right now
         */
        void grows(float share, int layer);
    }

    private record Placed(BlockPos pos, BlockState state) {
    }

    private final ServerWorld world;
    private final List<BlockBox> cleared = new ArrayList<>();
    private final List<Placed> blocks = new ArrayList<>();
    private final Watcher watcher;
    private final Runnable whenDone;
    private final Runnable furnish;
    private final int perTick;
    private int clearing;
    private int placing;
    private int joining;

    /**
     * @param origin where the plan's own middle goes
     * @param ticks  how long it takes to go up, if the server is fast enough
     */
    Construction(ServerWorld world, Blueprint plan, BlockPos origin, BlockRotation turn, int ticks, Watcher watcher, Runnable whenDone) {
        this.world = world;
        this.watcher = watcher;
        this.whenDone = whenDone;
        this.furnish = () -> {
            plan.eachChest((place, loot) -> LootableInventory.setLootTable(world, world.random, place.rotate(turn).add(origin), loot));
            plan.residents(origin, turn).forEach(resident -> resident.moveIn(world));
        };
        for (BlockBox box : plan.cleared()) {
            BlockPos low = new BlockPos(box.getMinX(), box.getMinY(), box.getMinZ()).rotate(turn).add(origin);
            BlockPos high = new BlockPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()).rotate(turn).add(origin);
            cut(BlockBox.create(low, high));
        }
        cleared.sort(Comparator.comparingInt(BlockBox::getMinY).reversed());
        plan.eachFooting((place, state) -> sink(place.rotate(turn).add(origin), state.rotate(turn)));
        plan.eachBlock((place, state) -> blocks.add(new Placed(place.rotate(turn).add(origin), state.rotate(turn))));
        // From the bottom to the top, and within a layer chunk by chunk.
        blocks.sort(Comparator.<Placed>comparingInt(block -> block.pos.getY())
                .thenComparingInt(block -> block.pos.getX() >> 4).thenComparingInt(block -> block.pos.getZ() >> 4));
        this.perTick = Math.max(BATCH, blocks.size() / Math.max(1, ticks));
    }

    /** Cuts a box along the borders of the chunk sections, so that empty ones can be skipped as a whole. */
    private void cut(BlockBox box) {
        for (int y = box.getMinY(); y <= box.getMaxY(); y = nextBorder(y)) {
            for (int x = box.getMinX(); x <= box.getMaxX(); x = nextBorder(x)) {
                for (int z = box.getMinZ(); z <= box.getMaxZ(); z = nextBorder(z)) {
                    cleared.add(new BlockBox(x, y, z, Math.min(nextBorder(x) - 1, box.getMaxX()),
                            Math.min(nextBorder(y) - 1, box.getMaxY()), Math.min(nextBorder(z) - 1, box.getMaxZ())));
                }
            }
        }
    }

    private static int nextBorder(int from) {
        return Math.floorDiv(from, SECTION) * SECTION + SECTION;
    }

    private void sink(BlockPos top, BlockState state) {
        BlockPos.Mutable below = top.mutableCopy();
        for (int depth = 0; depth < DEEPEST_FOOTING && !world.isOutOfHeightLimit(below); depth++) {
            BlockState ground = world.getBlockState(below);
            if (!ground.isReplaceable() && ground.getFluidState().isEmpty() && ground.isOpaqueFullCube(world, below)) {
                return;
            }
            blocks.add(new Placed(below.toImmutable(), state));
            below.move(0, -1, 0);
        }
    }

    /**
     * Works for a part of a tick.
     *
     * @return whether anything is left to do
     */
    boolean work() {
        long end = System.nanoTime() + MOST_NANOS;
        while (clearing < cleared.size()) {
            empty(cleared.get(clearing++));
            if (System.nanoTime() > end) {
                return true;
            }
        }
        int until = Math.min(blocks.size(), placing + perTick);
        if (placing < blocks.size()) {
            while (placing < until && System.nanoTime() < end) {
                for (int batch = Math.min(until, placing + BATCH); placing < batch; placing++) {
                    place(blocks.get(placing));
                }
            }
            watcher.grows((float) placing / blocks.size(), blocks.get(placing - 1).pos.getY());
            return true;
        }
        while (joining < blocks.size()) {
            for (int batch = Math.min(blocks.size(), joining + BATCH); joining < batch; joining++) {
                join(blocks.get(joining).pos);
            }
            if (System.nanoTime() > end) {
                return true;
            }
        }
        furnish.run();
        whenDone.run();
        return false;
    }

    private void empty(BlockBox box) {
        int height = world.getSectionIndex(box.getMinY());
        if (height < 0 || height >= world.countVerticalSections()) {
            return;
        }
        ChunkSection section = world.getChunk(box.getMinX() >> 4, box.getMinZ() >> 4).getSection(height);
        if (section.isEmpty()) {
            return;
        }
        for (BlockPos pos : BlockPos.iterate(box.getMinX(), box.getMinY(), box.getMinZ(), box.getMaxX(), box.getMaxY(), box.getMaxZ())) {
            if (!world.getBlockState(pos).isAir()) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), QUIETLY);
            }
        }
    }

    private void place(Placed block) {
        if (world.getBlockState(block.pos) != block.state) {
            world.setBlockState(block.pos, block.state, QUIETLY);
        }
    }

    /** Lets fences, stairs and long benches take the shape that fits their neighbours, now that those are there. */
    private void join(BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || state.isOpaqueFullCube(world, pos)) {
            return;
        }
        BlockState joined = Block.postProcessState(state, world, pos);
        if (joined != state) {
            world.setBlockState(pos, joined, QUIETLY);
        }
    }
}
