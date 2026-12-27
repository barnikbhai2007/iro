package com.wizardingcraft.block;

import com.mojang.serialization.MapCodec;
import com.wizardingcraft.block.entity.TidewellBlockEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import com.wizardingcraft.travel.TidewellNetwork;
import com.wizardingcraft.travel.TidewellTravelService;
import com.wizardingcraft.travel.Tidewells;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** A stone basin. Moonsalt wakes it for half a minute, and whoever steps in then can go to any other well they have found. */
public class TidewellBlock extends BlockWithEntity {
    public static final MapCodec<TidewellBlock> CODEC = createCodec(TidewellBlock::new);
    public static final BooleanProperty LIT = Properties.LIT;
    public static final int LIT_TICKS = 600;
    private static final int MOONLIGHT = 0xCFE2FF;
    private static final int DEPTHS = 0x5B7BE8;
    /** So close to the middle one stands in the water and not on the rim. */
    private static final double POOL = 0.42;
    private static final double RIM = 0.4;
    private static final VoxelShape SHAPE = VoxelShapes.union(createCuboidShape(2, 0, 2, 14, 1, 14), createCuboidShape(0, 0, 0, 16, 9, 2.5),
            createCuboidShape(0, 0, 13.5, 16, 9, 16), createCuboidShape(0, 0, 2.5, 2.5, 9, 13.5), createCuboidShape(13.5, 0, 2.5, 16, 9, 13.5));
    private static final SoundMix WAKES = SoundMix.of(SoundEvents.BLOCK_CONDUIT_ACTIVATE, 1.0F, 1.4F).and(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.0F, 1.2F)
            .and(SoundEvents.ENTITY_GENERIC_SPLASH, 0.6F, 1.3F);
    private static final SoundMix SLEEPS = SoundMix.of(SoundEvents.BLOCK_CONDUIT_DEACTIVATE, 0.6F, 1.3F);

    public TidewellBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(LIT, false));
    }

    @Override
    protected MapCodec<TidewellBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    /** Fills a well with moonlight for a while. */
    public static void wake(ServerWorld world, BlockPos pos, int ticks) {
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof TidewellBlock)) {
            return;
        }
        if (!state.get(LIT)) {
            world.setBlockState(pos, state.with(LIT, true));
            Vec3d pool = Vec3d.ofBottomCenter(pos).add(0.0, 0.55, 0.0);
            WAKES.playAt(world, pool);
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.HELIX, pool).colors(MOONLIGHT, DEPTHS).intensity(0.55F).ticks(34).build());
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, pool.add(0.0, 0.3, 0.0)).colors(MOONLIGHT, DEPTHS).intensity(1.2F).ticks(16).build());
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHOCKWAVE, pool).colors(MOONLIGHT, DEPTHS).intensity(2.2F).ticks(14).build());
        }
        world.scheduleBlockTick(pos, state.getBlock(), ticks);
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(LIT)) {
            world.setBlockState(pos, state.with(LIT, false));
            SLEEPS.playAt(world, Vec3d.ofCenter(pos));
        }
    }

    @Override
    protected void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (!(world instanceof ServerWorld server)) {
            return;
        }
        if (entity instanceof ItemEntity item && item.getStack().isOf(ModItems.MOONSALT) && !state.get(LIT)) {
            item.getStack().decrement(1);
            if (item.getStack().isEmpty()) {
                item.discard();
            }
            wake(server, pos, LIT_TICKS);
        } else if (state.get(LIT) && entity instanceof ServerPlayerEntity player && !player.isSpectator() && !player.hasVehicle() && isInPool(pos, player)) {
            TidewellTravelService.stepIn(player, Tidewells.at(server, pos));
        }
    }

    private static boolean isInPool(BlockPos pos, Entity entity) {
        Vec3d from = entity.getPos().subtract(Vec3d.ofBottomCenter(pos));
        return Math.max(Math.abs(from.x), Math.abs(from.z)) < POOL && from.y < RIM;
    }

    /** A name tag gives a well its name. */
    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (stack.isOf(ModItems.MOONSALT)) {
            // The salt knows what to do with a well.
            return ItemActionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        Text name = stack.isOf(Items.NAME_TAG) ? stack.get(DataComponentTypes.CUSTOM_NAME) : null;
        if (name == null) {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (world instanceof ServerWorld server) {
            Tidewells.rename(server, pos, name.getString());
            stack.decrementUnlessCreative(1, player);
            player.sendMessage(Text.translatable("message.wizardingcraft.tidewell.named", name), true);
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world instanceof ServerWorld server) {
            player.sendMessage(Text.translatable("message.wizardingcraft.tidewell." + (state.get(LIT) ? "lit" : "dark"), Tidewells.at(server, pos).displayName()), true);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world instanceof ServerWorld server) {
            TidewellNetwork network = TidewellNetwork.get(server.getServer());
            network.findAt(world.getRegistryKey(), pos).ifPresent(well -> network.remove(well.id()));
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new TidewellBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }
}
