package com.wizardingcraft.block;

import com.wizardingcraft.block.entity.HouseDoorBlockEntity;
import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModBlockEntities;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.world.build.Blueprint;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.jetbrains.annotations.Nullable;

/**
 * The door of a House's common room, three blocks wide and three high. It opens by itself for its own House, and for
 * anybody for a while after a Latchlift.
 */
public class HouseDoorBlock extends FacingPropBlock implements BlockEntityProvider, Latched {
    public static final BooleanProperty OPEN = Properties.OPEN;
    /** Counted from the lower left corner, row by row, by somebody who stands in front of it. */
    public static final IntProperty PART = IntProperty.of("part", 0, 8);
    public static final int WIDTH = 3;
    public static final int MIDDLE = 4;

    private static final int LATCHLIFT_TICKS = 160;

    private final House house;

    public HouseDoorBlock(House house, Settings settings) {
        super(Block.createCuboidShape(0, 0, 6, 16, 16, 10), Support.NONE, settings);
        this.house = house;
        setDefaultState(getDefaultState().with(OPEN, false).with(PART, MIDDLE));
    }

    public House house() {
        return house;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(OPEN, PART);
    }

    /** Draws a whole door into a plan, with its foot in the middle at the given place. */
    public static void draw(Blueprint plan, Block door, int x, int y, int z, Direction front) {
        BlockState state = door.getDefaultState().with(FACING, front);
        for (int part = 0; part < WIDTH * WIDTH; part++) {
            BlockPos at = placeOf(new BlockPos(x, y + 1, z), front, part);
            plan.set(at.getX(), at.getY(), at.getZ(), state.with(PART, part));
        }
    }

    /** Where a part is, given the middle of the door. */
    private static BlockPos placeOf(BlockPos middle, Direction front, int part) {
        return middle.offset(front.rotateYCounterclockwise(), part % WIDTH - 1).up(part / WIDTH - 1);
    }

    public static BlockPos middleOf(BlockPos pos, BlockState state) {
        int part = state.get(PART);
        return pos.offset(state.get(FACING).rotateYCounterclockwise(), 1 - part % WIDTH).up(1 - part / WIDTH);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext context) {
        BlockState state = super.getPlacementState(context);
        if (state == null) {
            return null;
        }
        BlockPos middle = context.getBlockPos().up();
        for (int part = 0; part < WIDTH * WIDTH; part++) {
            BlockPos at = placeOf(middle, state.get(FACING), part);
            if (!context.getWorld().getBlockState(at).canReplace(context) || context.getWorld().isOutOfHeightLimit(at)) {
                return null;
            }
        }
        return state.with(PART, 1);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        for (int part = 0; part < WIDTH * WIDTH; part++) {
            world.setBlockState(placeOf(pos.up(), state.get(FACING), part), state.with(PART, part), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
                                                   WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        int part = state.get(PART);
        Direction left = state.get(FACING).rotateYClockwise();
        boolean belongs = direction == left ? part % WIDTH > 0
                : direction == left.getOpposite() ? part % WIDTH < WIDTH - 1
                : direction == Direction.DOWN ? part >= WIDTH
                : direction == Direction.UP && part < WIDTH * (WIDTH - 1);
        // Where one piece goes, the others follow.
        return belongs && !neighbor.isOf(this) ? Blocks.AIR.getDefaultState() : state;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(OPEN) ? VoxelShapes.empty() : super.getOutlineShape(state, world, pos, context);
    }

    @Override
    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return state.get(OPEN);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world instanceof ServerWorld server) {
            Vec3d middle = Vec3d.ofCenter(middleOf(pos, state));
            SoundMix.of(SoundEvents.BLOCK_CHEST_LOCKED, 0.8F, 0.7F).and(SoundEvents.BLOCK_COPPER_HIT, 0.8F, 0.6F).playAt(server, middle);
            player.sendMessage(Text.translatable("block.wizardingcraft.house_door.closed", house.displayName()), true);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public void lift(ServerPlayerEntity caster, ServerWorld world, BlockPos pos, BlockState state) {
        if (world.getBlockEntity(middleOf(pos, state)) instanceof HouseDoorBlockEntity door) {
            door.unlock(LATCHLIFT_TICKS);
        }
    }

    /** Opens or closes all nine parts. */
    public void swing(ServerWorld world, BlockPos middle, BlockState state, boolean open) {
        for (int part = 0; part < WIDTH * WIDTH; part++) {
            BlockPos at = placeOf(middle, state.get(FACING), part);
            BlockState there = world.getBlockState(at);
            if (there.isOf(this)) {
                world.setBlockState(at, there.with(OPEN, open), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            }
        }
        float pitch = open ? 1.0F : 0.8F;
        SoundMix sound = switch (house) {
            case KILN -> SoundMix.of(SoundEvents.BLOCK_IRON_DOOR_OPEN, 0.9F, 0.6F).and(SoundEvents.ITEM_FIRECHARGE_USE, 0.35F, 0.6F);
            case BRIAR -> SoundMix.of(SoundEvents.BLOCK_AZALEA_LEAVES_BREAK, 1.0F, 0.6F).and(SoundEvents.BLOCK_WOODEN_DOOR_OPEN, 0.5F, 0.6F);
            case COMET -> SoundMix.of(SoundEvents.BLOCK_COPPER_DOOR_OPEN, 0.8F, 1.2F).and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 0.8F);
            case TIDE -> SoundMix.of(SoundEvents.ENTITY_DOLPHIN_SPLASH, 0.6F, 0.7F).and(SoundEvents.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.8F, 1.1F);
        };
        sound.playAt(world, Vec3d.ofCenter(middle), pitch);
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(PART) == MIDDLE ? new HouseDoorBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return type == ModBlockEntities.HOUSE_DOOR ? (in, pos, here, door) -> ((HouseDoorBlockEntity) door).tick(in, pos, here) : null;
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.ENTITYBLOCK_ANIMATED;
    }
}
