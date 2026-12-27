package com.wizardingcraft.block;

import com.wizardingcraft.block.entity.HouseBannerBlockEntity;
import com.wizardingcraft.house.House;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShapes;

/** A House's banner. It hangs from a brass rail on a wall and reaches three blocks down. */
public class HouseBannerBlock extends FacingPropBlock implements BlockEntityProvider {
    private final House house;

    public HouseBannerBlock(House house, Settings settings) {
        super(VoxelShapes.union(Block.createCuboidShape(0, 12, 9, 16, 16, 13), Block.createCuboidShape(2, 0, 10.5, 14, 12, 12)),
                Support.WALL, settings);
        this.house = house;
    }

    public House house() {
        return house;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new HouseBannerBlockEntity(pos, state);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.ENTITYBLOCK_ANIMATED;
    }
}
