package com.wizardingcraft.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A slatted crate from the harbour. Use it to fill it with the day's catch or to empty it. */
public class HarborCrateBlock extends PropBlock {
    public static final BooleanProperty FILLED = BooleanProperty.of("filled");

    public HarborCrateBlock(Settings settings) {
        super(Block.createCuboidShape(0, 0, 0, 16, 14, 16), settings);
        setDefaultState(getStateManager().getDefaultState().with(FILLED, true));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FILLED);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.canModifyBlocks()) {
            return ActionResult.PASS;
        }
        boolean filled = !state.get(FILLED);
        world.setBlockState(pos, state.with(FILLED, filled), Block.NOTIFY_ALL);
        world.playSound(player, pos, filled ? SoundEvents.BLOCK_BARREL_CLOSE : SoundEvents.BLOCK_BARREL_OPEN, SoundCategory.BLOCKS, 0.6F, 1.1F);
        world.playSound(player, pos, SoundEvents.ENTITY_COD_FLOP, SoundCategory.BLOCKS, 0.7F, filled ? 0.9F : 1.2F);
        return ActionResult.success(world.isClient);
    }
}
