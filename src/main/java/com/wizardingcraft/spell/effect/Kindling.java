package com.wizardingcraft.spell.effect;

import com.wizardingcraft.block.BrazierBlock;
import com.wizardingcraft.mixin.FurnaceAccessor;
import com.wizardingcraft.registry.ModBlocks;
import net.minecraft.block.AbstractCandleBlock;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.CandleBlock;
import net.minecraft.block.CandleCakeBlock;
import net.minecraft.block.TntBlock;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldEvents;
import net.minecraft.world.event.GameEvent;

/** What catches when fire washes over it, and what goes out when water does. */
public final class Kindling {
    /** Enough for a furnace to finish three things. */
    private static final int FURNACE_TICKS = 600;

    private Kindling() {
    }

    /** Whether somebody would point a flame at this on purpose. */
    public static boolean canCatch(BlockState state) {
        return CampfireBlock.canBeLit(state) || CandleBlock.canBeLit(state) || CandleCakeBlock.canBeLit(state)
                || state.getBlock() instanceof AbstractFurnaceBlock && !state.get(AbstractFurnaceBlock.LIT)
                || state.getBlock() instanceof BrazierBlock && !state.get(BrazierBlock.LIT)
                || state.getBlock() instanceof TntBlock;
    }

    public static boolean canMelt(BlockState state) {
        return isIce(state) || state.isOf(Blocks.SNOW) || state.isOf(Blocks.SNOW_BLOCK);
    }

    /** Ice that is water when it is warm. */
    private static boolean isIce(BlockState state) {
        return state.isOf(Blocks.ICE) || state.isOf(Blocks.FROSTED_ICE) || state.isOf(ModBlocks.RIME_ICE);
    }

    public static boolean isAlight(BlockState state) {
        return state.isIn(BlockTags.FIRE) || CampfireBlock.isLitCampfire(state) || AbstractCandleBlock.isLitCandle(state)
                || state.getBlock() instanceof BrazierBlock && state.get(BrazierBlock.LIT);
    }

    /** Fire reaches a block. */
    public static void heat(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (canMelt(state)) {
            melt(world, pos, state);
        } else if (canCatch(state)) {
            light(world, pos, state);
        }
    }

    private static void light(ServerWorld world, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof BrazierBlock) {
            BrazierBlock.setLit(world, pos, state, true);
            return;
        }
        if (state.getBlock() instanceof TntBlock) {
            TntBlock.primeTnt(world, pos);
            world.removeBlock(pos, false);
            return;
        }
        if (world.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace) {
            FurnaceAccessor heat = (FurnaceAccessor) furnace;
            if (heat.wizardingcraft$getBurnTime() >= FURNACE_TICKS) {
                return;
            }
            heat.wizardingcraft$setBurnTime(FURNACE_TICKS);
            heat.wizardingcraft$setFuelTime(FURNACE_TICKS);
            furnace.markDirty();
        }
        world.setBlockState(pos, state.with(Properties.LIT, true), Block.NOTIFY_ALL_AND_REDRAW);
        world.emitGameEvent(null, GameEvent.BLOCK_CHANGE, pos);
        world.playSound(null, pos, SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.BLOCKS, 0.6F, 1.1F);
    }

    private static void melt(ServerWorld world, BlockPos pos, BlockState state) {
        boolean turnsToWater = isIce(state) && !world.getDimension().ultrawarm();
        world.setBlockState(pos, turnsToWater ? Blocks.WATER.getDefaultState() : Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        world.updateNeighbor(pos, state.getBlock(), pos);
        world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.25F, 1.7F);
    }

    /** Water reaches a block. */
    public static void quench(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isIn(BlockTags.FIRE)) {
            world.syncWorldEvent(null, WorldEvents.FIRE_EXTINGUISHED, pos, 0);
            world.removeBlock(pos, false);
        } else if (CampfireBlock.isLitCampfire(state)) {
            CampfireBlock.extinguish(null, world, pos, state);
            world.setBlockState(pos, state.with(CampfireBlock.LIT, false), Block.NOTIFY_ALL_AND_REDRAW);
            world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.BLOCKS, 1.0F, 1.0F);
        } else if (AbstractCandleBlock.isLitCandle(state)) {
            AbstractCandleBlock.extinguish(null, state, world, pos);
        } else if (state.getBlock() instanceof BrazierBlock) {
            BrazierBlock.setLit(world, pos, state, false);
        }
    }
}
