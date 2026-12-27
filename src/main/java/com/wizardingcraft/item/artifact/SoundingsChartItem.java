package com.wizardingcraft.item.artifact;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** A sea chart that listens. What it shows is drawn by the client of whoever holds it. */
public class SoundingsChartItem extends Item {
    /** How far away something can be and still answer, in blocks. */
    public static final double REACH = 80.0;
    /** Ticks between one ripple and the next. */
    public static final int EVERY = 40;

    public SoundingsChartItem(Settings settings) {
        super(settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.wizardingcraft.soundings_chart").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.wizardingcraft.soundings_chart.use").formatted(Formatting.DARK_AQUA));
    }
}
