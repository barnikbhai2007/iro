package com.wizardingcraft.block;

import com.wizardingcraft.block.entity.GlassFloatBlockEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** A netted glass float with a flame inside. It hangs in the air by itself and drifts gently up and down. */
public class GlassFloatBlock extends PropBlock implements BlockEntityProvider {
    public GlassFloatBlock(Settings settings) {
        super(Block.createCuboidShape(3, 2, 3, 13, 15, 13), settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new GlassFloatBlockEntity(pos, state);
    }

    /** Drawn by its own renderer, so that it can move. */
    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.ENTITYBLOCK_ANIMATED;
    }
}
