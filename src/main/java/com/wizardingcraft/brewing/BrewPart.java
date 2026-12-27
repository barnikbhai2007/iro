package com.wizardingcraft.brewing;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.List;
import java.util.Optional;

/** What goes into a brew, and the colour it gives the water. */
public enum BrewPart {
    MUSHROOM(0xC9694A, Items.RED_MUSHROOM, Items.BROWN_MUSHROOM),
    HONEY(0xF5A623, Items.HONEY_BOTTLE),
    MELON(0xFF7A5C, Items.GLISTERING_MELON_SLICE),
    GOLD(0xFFD83D, Items.GOLD_INGOT),
    GLOWSTONE(0xFFC95C, Items.GLOWSTONE_DUST, Items.GLOWSTONE),
    BLAZE(0xFF8A1F, Items.BLAZE_POWDER),
    RABBIT_FOOT(0xC9A274, Items.RABBIT_FOOT),
    SPIDER_EYE(0xC02A4A, Items.SPIDER_EYE),
    KELP(0x3E9F4A, Items.KELP, Items.DRIED_KELP),
    SUGAR(0xF2F5FF, Items.SUGAR),
    PETALS(0xFF9CCB, Items.PINK_PETALS),
    TEAR(0xDDF3F5, Items.GHAST_TEAR),
    POPPY(0xE03A3A, Items.POPPY),
    FERMENTED_EYE(0x8A3B6B, Items.FERMENTED_SPIDER_EYE),
    MEMBRANE(0x9A8FC4, Items.PHANTOM_MEMBRANE);

    private final int color;
    private final List<Item> items;

    BrewPart(int color, Item... items) {
        this.color = color;
        this.items = List.of(items);
    }

    public static Optional<BrewPart> of(ItemStack stack) {
        for (BrewPart part : values()) {
            if (part.items.contains(stack.getItem())) {
                return Optional.of(part);
            }
        }
        return Optional.empty();
    }

    public int color() {
        return color;
    }

    /** The items that count as this, the usual one first. */
    public List<Item> items() {
        return items;
    }
}
