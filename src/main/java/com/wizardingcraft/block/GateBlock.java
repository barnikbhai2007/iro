package com.wizardingcraft.block;

import com.wizardingcraft.block.entity.GateBlockEntity;
import com.wizardingcraft.galeball.GateKind;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** The foot of an eight-sided goal gate. The ring above it is drawn by a renderer and is not solid. */
public class GateBlock extends PropBlock implements BlockEntityProvider {
    /** The way the ball flies through. */
    public static final EnumProperty<Direction.Axis> AXIS = Properties.HORIZONTAL_AXIS;

    private final GateKind kind;

    public GateBlock(GateKind kind, Settings settings) {
        super(Block.createCuboidShape(3, 0, 3, 13, 8, 13), settings);
        this.kind = kind;
        setDefaultState(getStateManager().getDefaultState().with(AXIS, Direction.Axis.Z));
    }

    public GateKind kind() {
        return kind;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(AXIS, context.getHorizontalPlayerFacing().getAxis());
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        boolean quarter = rotation == BlockRotation.CLOCKWISE_90 || rotation == BlockRotation.COUNTERCLOCKWISE_90;
        return quarter ? state.with(AXIS, state.get(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new GateBlockEntity(pos, state);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.ENTITYBLOCK_ANIMATED;
    }
}
