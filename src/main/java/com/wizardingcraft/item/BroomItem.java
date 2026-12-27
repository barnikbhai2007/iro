package com.wizardingcraft.item;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.registry.ModEntities;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** A broom in the hand. Using it mounts it on the spot, even in mid-air. Sneaking leaves it floating beside the player. */
public class BroomItem extends Item {
    private static final int REST_TICKS = 10;

    private final BroomKind kind;

    public BroomItem(BroomKind kind, Settings settings) {
        super(settings);
        this.kind = kind;
    }

    public BroomKind kind() {
        return kind;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.hasVehicle() || user.shouldCancelInteraction()) {
            return TypedActionResult.pass(stack);
        }
        if (user instanceof ServerPlayerEntity player) {
            BroomEntity broom = release(player.getServerWorld(), stack, player.getPos(), player.getYaw());
            broom.setVelocity(player.getVelocity().multiply(1.0, 0.5, 1.0));
            broom.carry(player);
            finish(player, stack);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity user = context.getPlayer();
        if (user == null || !user.shouldCancelInteraction()) {
            return ActionResult.PASS;
        }
        Vec3d spot = Vec3d.ofBottomCenter(new ItemPlacementContext(context).getBlockPos());
        if (!context.getWorld().isSpaceEmpty(null, ModEntities.BROOM.getDimensions().getBoxAt(spot))) {
            return ActionResult.FAIL;
        }
        if (user instanceof ServerPlayerEntity player) {
            BroomEntity broom = release(player.getServerWorld(), context.getStack(), spot, player.getYaw() + 90.0F);
            broom.getWorld().playSound(null, spot.x, spot.y, spot.z, SoundEvents.ENTITY_PHANTOM_FLAP, SoundCategory.PLAYERS, 0.6F, 1.5F);
            finish(player, context.getStack());
        }
        return ActionResult.success(context.getWorld().isClient);
    }

    private void finish(ServerPlayerEntity player, ItemStack stack) {
        player.incrementStat(Stats.USED.getOrCreateStat(this));
        stack.decrementUnlessCreative(1, player);
        player.getItemCooldownManager().set(this, REST_TICKS);
    }

    /** Lets a broom out into the world. It stays the same broom it was before it was last taken away. */
    public static BroomEntity release(ServerWorld world, ItemStack stack, Vec3d pos, float yaw) {
        BroomEntity broom = new BroomEntity(ModEntities.BROOM, world);
        if (stack.getItem() instanceof BroomItem item) {
            broom.setKind(item.kind);
        }
        broom.setCustomName(stack.get(DataComponentTypes.CUSTOM_NAME));
        broom.recognize(world, stack.get(ModComponents.BROOM_ID));
        broom.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0.0F);
        world.spawnEntity(broom);
        return broom;
    }

    /** The item for a broom that is taken out of the world. */
    public ItemStack stackOf(BroomEntity broom) {
        ItemStack stack = new ItemStack(this);
        UUID id = broom.getUuid();
        stack.set(ModComponents.BROOM_ID, id);
        if (broom.hasCustomName()) {
            stack.set(DataComponentTypes.CUSTOM_NAME, broom.getCustomName());
        }
        return stack;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.wizardingcraft.broom." + kind.asString()).formatted(Formatting.GRAY, Formatting.ITALIC));
        tooltip.add(Text.translatable("tooltip.wizardingcraft.broom.speed", plain(kind.topSpeed())).formatted(Formatting.GOLD));
        tooltip.add(Text.translatable("tooltip.wizardingcraft.broom.boost", plain(kind.topSpeed() * kind.boost())).formatted(Formatting.GOLD));
    }

    private static String plain(double number) {
        return String.format(Locale.ROOT, "%.0f", number);
    }
}
