package com.wizardingcraft.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/** What a Tidegate is built of. The wave in the stone shines while the gate next to it is open. */
public class TidegateStoneBlock extends Block {
    public static final BooleanProperty LIT = Properties.LIT;

    public TidegateStoneBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(LIT, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(LIT, touchesVeil(context.getWorld(), context.getBlockPos()));
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return state.with(LIT, touchesVeil(world, pos));
    }

    private static boolean touchesVeil(BlockView world, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (world.getBlockState(pos.offset(side)).getBlock() instanceof TidegateVeilBlock) {
                return true;
            }
        }
        return false;
    }
}
