package com.wizardingcraft.item.artifact;

import com.wizardingcraft.block.TidewellBlock;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;

import java.util.List;

/** Dried moonlight. A pinch of it wakes a tidewell. */
public class MoonsaltItem extends Item {
    public MoonsaltItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        BlockState state = context.getWorld().getBlockState(context.getBlockPos());
        if (!(state.getBlock() instanceof TidewellBlock) || state.get(TidewellBlock.LIT)) {
            return ActionResult.PASS;
        }
        if (context.getWorld() instanceof ServerWorld world) {
            TidewellBlock.wake(world, context.getBlockPos(), TidewellBlock.LIT_TICKS);
            context.getStack().decrementUnlessCreative(1, context.getPlayer());
        }
        return ActionResult.success(context.getWorld().isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.wizardingcraft.moonsalt").formatted(Formatting.GRAY));
    }
}
