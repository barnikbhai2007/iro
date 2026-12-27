package com.wizardingcraft.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** A ship's bulkhead lamp. It stands or hangs like a lantern. */
public class BrassLampBlock extends LanternBlock {
    private static final VoxelShape STANDING = Block.createCuboidShape(4.5, 0, 4.5, 11.5, 12, 11.5);
    private static final VoxelShape HUNG = Block.createCuboidShape(4.5, 1, 4.5, 11.5, 16, 11.5);

    public BrassLampBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(HANGING) ? HUNG : STANDING;
    }
}
