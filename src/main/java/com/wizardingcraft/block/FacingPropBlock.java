package com.wizardingcraft.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

import java.util.Map;

/** A decoration with a front. It is placed looking at the player, or away from the wall it hangs on. */
public class FacingPropBlock extends Block {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

    private final Map<Direction, VoxelShape> shapes;
    private final Support support;

    /** @param shape the space it takes up when it faces north */
    public FacingPropBlock(VoxelShape shape, Support support, Settings settings) {
        super(settings);
        this.shapes = Shapes.turned(shape);
        this.support = support;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        if (support != Support.WALL) {
            BlockState state = getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
            return state.canPlaceAt(context.getWorld(), context.getBlockPos()) ? state : null;
        }
        for (Direction looking : context.getPlacementDirections()) {
            if (looking.getAxis().isHorizontal()) {
                BlockState state = getDefaultState().with(FACING, looking.getOpposite());
                if (state.canPlaceAt(context.getWorld(), context.getBlockPos())) {
                    return state;
                }
            }
        }
        return null;
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return support.holds(state, world, pos);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return direction == support.side(state) && !state.canPlaceAt(world, pos)
                ? Blocks.AIR.getDefaultState()
                : super.getStateForNeighborUpdate(state, direction, neighbor, world, pos, neighborPos);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shapes.get(state.get(FACING));
    }

    @Override
    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
