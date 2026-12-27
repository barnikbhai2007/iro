package com.wizardingcraft.block;

import com.mojang.serialization.MapCodec;
import com.wizardingcraft.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.IceBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

/**
 * Water that Rimebind froze over. It holds for a quarter of a minute, day or night, cracks three times as a
 * warning and is water again. The game's own frosted ice would last for ever in the dark.
 */
public class RimeIceBlock extends IceBlock {
    private static final MapCodec<RimeIceBlock> CODEC = createCodec(RimeIceBlock::new);
    /** How badly it is cracked. */
    public static final IntProperty CRACKS = Properties.AGE_3;
    private static final int MOST_CRACKS = 3;
    private static final int FIRM_TICKS = 240;
    private static final int TICKS_PER_CRACK = 17;
    /** So that a whole path does not give way in the same moment. */
    private static final int STRAY_TICKS = 12;

    public RimeIceBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(CRACKS, 0));
    }

    @Override
    public MapCodec<RimeIceBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(CRACKS);
    }

    /** Whether there is still water here with nothing but air above it, and nobody swimming in it. */
    public static boolean canFreeze(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.isOf(Blocks.WATER) && state.getFluidState().isStill() && world.getBlockState(pos.up()).isAir()
                && world.canPlace(ModBlocks.RIME_ICE.getDefaultState(), pos, ShapeContext.absent());
    }

    public static void freeze(ServerWorld world, BlockPos pos) {
        world.setBlockState(pos, ModBlocks.RIME_ICE.getDefaultState());
        world.scheduleBlockTick(pos, ModBlocks.RIME_ICE, FIRM_TICKS + world.random.nextInt(STRAY_TICKS));
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(CRACKS) < MOST_CRACKS) {
            world.setBlockState(pos, state.cycle(CRACKS), Block.NOTIFY_LISTENERS);
            world.scheduleBlockTick(pos, this, TICKS_PER_CRACK + random.nextInt(STRAY_TICKS));
            world.playSound(null, pos, SoundEvents.BLOCK_GLASS_HIT, SoundCategory.BLOCKS, 0.35F, 0.7F + 0.2F * state.get(CRACKS));
        } else {
            world.playSound(null, pos, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, 0.3F, 1.3F);
            melt(state, world, pos);
        }
    }

    @Override
    public ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }
}
