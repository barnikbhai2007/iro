package com.wizardingcraft.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.Direction;

/** Glass with a night sky in it. The aurora runs on from one block to the next, as if seen through water. */
public class TideglassBlock extends Block {
    public TideglassBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected boolean isSideInvisible(BlockState state, BlockState neighbor, Direction direction) {
        return neighbor.isOf(this) || super.isSideInvisible(state, neighbor, direction);
    }
}
