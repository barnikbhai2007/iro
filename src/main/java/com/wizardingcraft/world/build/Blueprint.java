package com.wizardingcraft.world.build;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * A building on paper. Places are counted from the building's own middle: x to the right, y up from the first layer
 * above the ground, z to the back. Whatever is drawn later covers what was there before.
 */
public final class Blueprint {
    private final Long2ObjectLinkedOpenHashMap<BlockState> blocks = new Long2ObjectLinkedOpenHashMap<>();
    private final Long2ObjectLinkedOpenHashMap<BlockState> footings = new Long2ObjectLinkedOpenHashMap<>();
    private final List<BlockBox> cleared = new ArrayList<>();

    public Blueprint set(int x, int y, int z, BlockState state) {
        blocks.put(BlockPos.asLong(x, y, z), state);
        return this;
    }

    public Blueprint set(int x, int y, int z, Block block) {
        return set(x, y, z, block.getDefaultState());
    }

    /** Fills a box. The corners may be given in any order. */
    public Blueprint fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
            for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    set(x, y, z, state);
                }
            }
        }
        return this;
    }

    public Blueprint fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        return fill(x0, y0, z0, x1, y1, z1, block.getDefaultState());
    }

    /** Takes back what was drawn here, so that this place stays the way the world has it. */
    public Blueprint erase(int x, int y, int z) {
        blocks.remove(BlockPos.asLong(x, y, z));
        return this;
    }

    /** What is drawn here so far, if anything. */
    public @Nullable BlockState at(int x, int y, int z) {
        return blocks.get(BlockPos.asLong(x, y, z));
    }

    /** Empties a box of whatever the world has there, before anything is built. */
    public Blueprint clear(int x0, int y0, int z0, int x1, int y1, int z1) {
        cleared.add(BlockBox.create(new BlockPos(x0, y0, z0), new BlockPos(x1, y1, z1)));
        return this;
    }

    /** Carries this column down from the given height until it stands on solid ground. */
    public Blueprint footing(int x, int y, int z, BlockState state) {
        footings.put(BlockPos.asLong(x, y, z), state);
        return this;
    }

    /** Copies another plan into this one, turned about its own middle. */
    public Blueprint stamp(Blueprint part, int x, int y, int z, BlockRotation turn) {
        part.blocks.forEach((place, state) -> {
            BlockPos at = BlockPos.fromLong(place).rotate(turn);
            set(at.getX() + x, at.getY() + y, at.getZ() + z, state.rotate(turn));
        });
        part.footings.forEach((place, state) -> {
            BlockPos at = BlockPos.fromLong(place).rotate(turn);
            footing(at.getX() + x, at.getY() + y, at.getZ() + z, state.rotate(turn));
        });
        for (BlockBox box : part.cleared) {
            BlockPos low = new BlockPos(box.getMinX(), box.getMinY(), box.getMinZ()).rotate(turn);
            BlockPos high = new BlockPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()).rotate(turn);
            cleared.add(BlockBox.create(low.add(x, y, z), high.add(x, y, z)));
        }
        return this;
    }

    public int size() {
        return blocks.size();
    }

    List<BlockBox> cleared() {
        return Collections.unmodifiableList(cleared);
    }

    void eachBlock(BiConsumer<BlockPos, BlockState> action) {
        blocks.forEach((place, state) -> action.accept(BlockPos.fromLong(place), state));
    }

    void eachFooting(BiConsumer<BlockPos, BlockState> action) {
        footings.forEach((place, state) -> action.accept(BlockPos.fromLong(place), state));
    }
}
