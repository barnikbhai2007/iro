package com.wizardingcraft.block;

import com.mojang.serialization.MapCodec;
import com.wizardingcraft.block.entity.DousedLightBlockEntity;
import com.wizardingcraft.light.Lamps;
import com.wizardingcraft.spell.SoundMix;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.Waterloggable;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

import java.util.List;

/** A torch or a lantern whose light somebody took. It looks, stands and breaks like the lamp it was, and a touch lights it again. */
public class DousedLightBlock extends BlockWithEntity implements Waterloggable {
    public static final MapCodec<DousedLightBlock> CODEC = createCodec(DousedLightBlock::new);
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    private static final SoundMix CATCHES = SoundMix.of(SoundEvents.ITEM_FLINTANDSTEEL_USE, 0.6F, 1.2F).and(SoundEvents.BLOCK_CANDLE_AMBIENT, 1.0F, 1.0F);

    public DousedLightBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<DousedLightBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    /** What burned here. */
    public static BlockState lampAt(BlockView world, BlockPos pos) {
        return world.getBlockEntity(pos) instanceof DousedLightBlockEntity dark ? dark.lamp() : Blocks.TORCH.getDefaultState();
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.canModifyBlocks()) {
            return ActionResult.PASS;
        }
        if (!world.isClient && Lamps.rekindle(world, pos)) {
            CATCHES.playAt(world, pos.toCenterPos());
        }
        return ActionResult.success(world.isClient);
    }

    /** Falls when the lamp would. */
    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(WATERLOGGED)) {
            world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        }
        return lampAt(world, pos).getStateForNeighborUpdate(direction, neighbor, world, pos, neighborPos).isAir() ? Blocks.AIR.getDefaultState() : state;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    @Override
    protected List<ItemStack> getDroppedStacks(BlockState state, LootContextParameterSet.Builder builder) {
        return builder.getOptional(LootContextParameters.BLOCK_ENTITY) instanceof DousedLightBlockEntity dark ? dark.lamp().getDroppedStacks(builder) : List.of();
    }

    @Override
    public ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state) {
        BlockState lamp = lampAt(world, pos);
        return lamp.getBlock().getPickStack(world, pos, lamp);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return lampAt(world, pos).getOutlineShape(world, pos, context);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return lampAt(world, pos).getCollisionShape(world, pos, context);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new DousedLightBlockEntity(pos, state);
    }
}
