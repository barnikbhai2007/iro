package com.wizardingcraft.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** Purple heather. It grows on soil and also clings to bare rock. */
public class HeatherBlock extends PlantBlock {
    public static final MapCodec<HeatherBlock> CODEC = createCodec(HeatherBlock::new);
    private static final VoxelShape SHAPE = Block.createCuboidShape(2, 0, 2, 14, 12, 14);

    public HeatherBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<HeatherBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return super.canPlantOnTop(floor, world, pos) || floor.isIn(BlockTags.BASE_STONE_OVERWORLD);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Vec3d moved = state.getModelOffset(world, pos);
        return SHAPE.offset(moved.x, moved.y, moved.z);
    }
}
