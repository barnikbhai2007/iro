package com.wizardingcraft.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldView;

/** What a decoration has to be fixed to. It drops when that is taken away. */
public enum Support {
    /** Stands anywhere. */
    NONE,
    /** Hangs on the block behind it. */
    WALL,
    /** Hangs from the block above it. */
    CEILING;

    /** The side of the decoration that has to touch something, or null if it needs nothing. */
    Direction side(BlockState state) {
        return switch (this) {
            case NONE -> null;
            case WALL -> state.get(Properties.HORIZONTAL_FACING).getOpposite();
            case CEILING -> Direction.UP;
        };
    }

    boolean holds(BlockState state, WorldView world, BlockPos pos) {
        Direction side = side(state);
        return side == null || Block.sideCoversSmallSquare(world, pos.offset(side), side.getOpposite());
    }
}
