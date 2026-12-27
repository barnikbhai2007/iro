package com.wizardingcraft.item;

import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.travel.TidegateTravel;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;

import java.util.List;

/** The fare for the crossing. Hold it against an arch of tidegate stone, and the water rises in it. */
public class FerryTokenItem extends Item {
    public FerryTokenItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!context.getWorld().getBlockState(context.getBlockPos()).isOf(ModBlocks.TIDEGATE_STONE)) {
            return ActionResult.PASS;
        }
        if (!(context.getWorld() instanceof ServerWorld world)) {
            return ActionResult.SUCCESS;
        }
        PlayerEntity player = context.getPlayer();
        if (!TidegateTravel.open(world, context.getBlockPos(), context.getSide())) {
            world.playSound(null, context.getBlockPos(), SoundEvents.BLOCK_COPPER_HIT, SoundCategory.BLOCKS, 0.8F, 1.4F);
            if (player != null) {
                player.sendMessage(Text.translatable("travel.wizardingcraft.no_arch"), true);
            }
            return ActionResult.CONSUME;
        }
        context.getStack().decrementUnlessCreative(1, player);
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("item.wizardingcraft.ferry_token.hint").formatted(Formatting.GRAY));
    }
}
