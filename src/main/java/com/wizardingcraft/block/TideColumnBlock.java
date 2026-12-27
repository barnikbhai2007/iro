package com.wizardingcraft.block;

import com.wizardingcraft.block.entity.TideColumnBlockEntity;
import com.wizardingcraft.house.House;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import org.jetbrains.annotations.Nullable;

/** A glass pipe that fills with glowing water as its House gains points. Stack it as high as you like. */
public class TideColumnBlock extends PropBlock implements BlockEntityProvider {
    public static final EnumProperty<ColumnPart> PART = EnumProperty.of("part", ColumnPart.class);

    private final House house;

    public TideColumnBlock(House house, Settings settings) {
        super(Block.createCuboidShape(2, 0, 2, 14, 16, 14), settings);
        this.house = house;
        setDefaultState(getDefaultState().with(PART, ColumnPart.LOWER));
    }

    public House house() {
        return house;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return joined(getDefaultState(), context.getWorld(), context.getBlockPos());
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return direction.getAxis().isVertical() ? joined(state, world, pos) : state;
    }

    private BlockState joined(BlockState state, BlockView world, BlockPos pos) {
        return state.with(PART, ColumnPart.between(world.getBlockState(pos.down()).isOf(this), world.getBlockState(pos.up()).isOf(this)));
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new TideColumnBlockEntity(pos, state);
    }
}
