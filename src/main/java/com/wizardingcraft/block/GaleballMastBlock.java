package com.wizardingcraft.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/** The copper mast that carries the goal gates. The lowest piece gets a stone foot. */
public class GaleballMastBlock extends Block {
    public static final BooleanProperty BASE = BooleanProperty.of("base");

    private static final VoxelShape POLE = Block.createCuboidShape(4, 0, 4, 12, 16, 12);
    private static final VoxelShape FOOT = VoxelShapes.union(Block.createCuboidShape(0, 0, 0, 16, 5, 16),
            Block.createCuboidShape(3, 5, 3, 13, 7, 13), POLE);

    public GaleballMastBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(BASE, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(BASE);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(BASE, !continuesFrom(context.getWorld().getBlockState(context.getBlockPos().down())));
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && continuesFrom(neighbor) ? state.with(BASE, false) : state;
    }

    private boolean continuesFrom(BlockState below) {
        return below.isOf(this) || below.getBlock() instanceof GateBlock;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(BASE) ? FOOT : POLE;
    }

    @Override
    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return false;
    }
}
