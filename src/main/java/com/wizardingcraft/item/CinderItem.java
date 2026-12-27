package com.wizardingcraft.item;

import com.wizardingcraft.entity.galeball.BallEntity;
import com.wizardingcraft.galeball.Carrying;
import com.wizardingcraft.galeball.CinderFlight;
import com.wizardingcraft.galeball.Matches;
import com.wizardingcraft.registry.ModComponents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/** The Cinder under somebody's arm. The longer they wind up, the harder they throw it. */
public class CinderItem extends Item {
    private static final int FOREVER = 72000;

    public CinderItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        return TypedActionResult.consume(user.getStackInHand(hand));
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return FOREVER;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.SPEAR;
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        user.swingHand(user.getActiveHand());
        if (!world.isClient) {
            Vec3d aim = user.getRotationVector();
            float power = CinderFlight.powerAfter(FOREVER - remainingUseTicks);
            Carrying.release(user, CinderFlight.handOf(user.getEyePos(), aim), CinderFlight.launch(aim, BallEntity.speedOf(user), power));
        }
    }

    /** A ball that belongs to a match goes when that is over. */
    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient && isLeftover(stack)) {
            stack.setCount(0);
        }
    }

    static boolean isLeftover(ItemStack stack) {
        Integer match = stack.get(ModComponents.MATCH);
        return match != null && Matches.byId(match).isEmpty();
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.wizardingcraft.cinder").formatted(Formatting.GRAY, Formatting.ITALIC));
        tooltip.add(Text.translatable("tooltip.wizardingcraft.cinder.throw").formatted(Formatting.GOLD));
    }
}
