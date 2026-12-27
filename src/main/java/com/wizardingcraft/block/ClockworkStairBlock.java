package com.wizardingcraft.block;

import com.wizardingcraft.block.entity.ClockworkStairBlockEntity;
import com.wizardingcraft.registry.ModBlockEntities;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** The works of the Clockwork Stair. Three long flights of steps turn around it, see {@code StairMotion}. */
public class ClockworkStairBlock extends FacingPropBlock implements BlockEntityProvider {
    public ClockworkStairBlock(Settings settings) {
        super(Block.createCuboidShape(0, 0, 0, 16, 16, 16), Support.NONE, settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ClockworkStairBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return type == ModBlockEntities.CLOCKWORK_STAIR ? (in, pos, here, stair) -> ((ClockworkStairBlockEntity) stair).tick(in) : null;
    }
}
