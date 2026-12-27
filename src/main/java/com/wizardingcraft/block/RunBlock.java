package com.wizardingcraft.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/** Furniture that joins up with its neighbours into one long piece, with legs only at the ends. */
public class RunBlock extends Block {
    /** The way the row runs. */
    public static final EnumProperty<Direction.Axis> AXIS = Properties.HORIZONTAL_AXIS;
    public static final EnumProperty<RunPart> PART = EnumProperty.of("part", RunPart.class);

    private final VoxelShape alongX;
    private final VoxelShape alongZ;

    /** @param shape the space it takes up when the row runs from west to east */
    public RunBlock(VoxelShape shape, Settings settings) {
        super(settings);
        this.alongX = shape;
        this.alongZ = Shapes.quarterTurn(shape);
        setDefaultState(getStateManager().getDefaultState().with(AXIS, Direction.Axis.X).with(PART, RunPart.SINGLE));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AXIS, PART);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        BlockPos pos = context.getBlockPos();
        Direction.Axis axis = context.getHorizontalPlayerFacing().rotateYClockwise().getAxis();
        // Next to a piece that is already there, carry its row on.
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockState neighbor = context.getWorld().getBlockState(pos.offset(side));
            if (neighbor.isOf(this) && neighbor.get(AXIS) == side.getAxis()) {
                axis = side.getAxis();
                break;
            }
        }
        return joined(getDefaultState().with(AXIS, axis), context.getWorld(), pos);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return direction.getAxis() == state.get(AXIS) ? joined(state, world, pos) : state;
    }

    private BlockState joined(BlockState state, BlockView world, BlockPos pos) {
        // The model's left is west. Turned to run along z, its left is north.
        Direction left = state.get(AXIS) == Direction.Axis.X ? Direction.WEST : Direction.NORTH;
        return state.with(PART, RunPart.between(joins(state, world, pos.offset(left)), joins(state, world, pos.offset(left.getOpposite()))));
    }

    private boolean joins(BlockState state, BlockView world, BlockPos other) {
        BlockState neighbor = world.getBlockState(other);
        return neighbor.isOf(this) && neighbor.get(AXIS) == state.get(AXIS);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(AXIS) == Direction.Axis.X ? alongX : alongZ;
    }

    @Override
    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        if (rotation == BlockRotation.NONE) {
            return state;
        }
        boolean alongX = state.get(AXIS) == Direction.Axis.X;
        BlockState turned = rotation == BlockRotation.CLOCKWISE_180 ? state : state.with(AXIS, alongX ? Direction.Axis.Z : Direction.Axis.X);
        // A quarter turn takes west to north, which keeps left on the left. The other turns swap the ends.
        boolean swaps = rotation == BlockRotation.CLOCKWISE_180 || rotation == (alongX ? BlockRotation.COUNTERCLOCKWISE_90 : BlockRotation.CLOCKWISE_90);
        return swaps ? turned.with(PART, swapped(state.get(PART))) : turned;
    }

    private static RunPart swapped(RunPart part) {
        return switch (part) {
            case LEFT -> RunPart.RIGHT;
            case RIGHT -> RunPart.LEFT;
            case SINGLE, MIDDLE -> part;
        };
    }
}
