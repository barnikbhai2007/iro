package com.wizardingcraft.block;

import com.mojang.serialization.MapCodec;
import com.wizardingcraft.block.entity.MagicalCauldronBlockEntity;
import com.wizardingcraft.brewing.BrewPart;
import com.wizardingcraft.registry.ModBlockEntities;
import com.wizardingcraft.spell.SpellFocus;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import org.jetbrains.annotations.Nullable;

/** Fill it, light a fire under it, drop the ingredients in, stir with a wand, and bottle what comes out. */
public class MagicalCauldronBlock extends BlockWithEntity {
    public static final MapCodec<MagicalCauldronBlock> CODEC = createCodec(MagicalCauldronBlock::new);
    public static final EnumProperty<Contents> CONTENTS = EnumProperty.of("contents", Contents.class);
    private static final VoxelShape SHAPE = VoxelShapes.union(
            createCuboidShape(1, 2, 1, 15, 4, 15), createCuboidShape(0, 4, 0, 16, 14, 2.5), createCuboidShape(0, 4, 13.5, 16, 14, 16),
            createCuboidShape(0, 4, 2.5, 2.5, 14, 13.5), createCuboidShape(13.5, 4, 2.5, 16, 14, 13.5),
            createCuboidShape(1, 0, 1, 5, 3, 5), createCuboidShape(11, 0, 1, 15, 3, 5), createCuboidShape(1, 0, 11, 5, 3, 15), createCuboidShape(11, 0, 11, 15, 3, 15));

    /** What is in it. */
    public enum Contents implements StringIdentifiable {
        NOTHING("nothing"), WATER("water"), BREW("brew");

        private final String name;

        Contents(String name) {
            this.name = name;
        }

        @Override
        public String asString() {
            return name;
        }
    }

    public MagicalCauldronBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(CONTENTS, Contents.NOTHING));
    }

    @Override
    protected MapCodec<MagicalCauldronBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(CONTENTS);
    }

    /** Whether what stands on this gets hot. */
    public static boolean isHot(BlockState below) {
        return below.isIn(BlockTags.FIRE) || CampfireBlock.isLitCampfire(below) || below.isOf(Blocks.LAVA) || below.isOf(Blocks.MAGMA_BLOCK)
                || below.getBlock() instanceof BrazierBlock && below.get(BrazierBlock.LIT);
    }

    /** Whether water can still go in. */
    public static boolean hasRoom(BlockState state) {
        return state.getBlock() instanceof MagicalCauldronBlock && state.get(CONTENTS) == Contents.NOTHING;
    }

    public static void fill(World world, BlockPos pos, BlockState state) {
        world.setBlockState(pos, state.with(CONTENTS, Contents.WATER));
        world.playSound(null, pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 1.0F, 1.0F);
        world.emitGameEvent(null, GameEvent.FLUID_PLACE, pos);
    }

    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof MagicalCauldronBlockEntity cauldron)) {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        Contents contents = state.get(CONTENTS);
        if (stack.getItem() instanceof SpellFocus) {
            if (player instanceof ServerPlayerEntity stirrer) {
                cauldron.stir(stirrer);
            }
        } else if (stack.isOf(Items.WATER_BUCKET) && contents == Contents.NOTHING) {
            if (!world.isClient) {
                fill(world, pos, state);
                player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, new ItemStack(Items.BUCKET)));
            }
        } else if (stack.isOf(Items.BUCKET) && contents == Contents.WATER && cauldron.isPlainWater()) {
            if (!world.isClient) {
                world.setBlockState(pos, state.with(CONTENTS, Contents.NOTHING));
                world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL, SoundCategory.BLOCKS, 1.0F, 1.0F);
                player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, new ItemStack(Items.WATER_BUCKET)));
            }
        } else if (stack.isOf(Items.GLASS_BOTTLE) && contents == Contents.BREW) {
            if (!world.isClient) {
                player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, cauldron.fillBottle()));
            }
        } else if (contents == Contents.WATER && BrewPart.of(stack).isPresent()) {
            if (player instanceof ServerPlayerEntity cook) {
                cauldron.offer(cook, stack);
            }
        } else {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (player instanceof ServerPlayerEntity reader && world.getBlockEntity(pos) instanceof MagicalCauldronBlockEntity cauldron) {
            reader.sendMessage(cauldron.describe(), true);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof MagicalCauldronBlockEntity cauldron) {
            ItemScatterer.spawn(world, pos, cauldron.ingredients());
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new MagicalCauldronBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return validateTicker(type, ModBlockEntities.MAGICAL_CAULDRON, world.isClient ? MagicalCauldronBlockEntity::tickClient : MagicalCauldronBlockEntity::tickServer);
    }
}
