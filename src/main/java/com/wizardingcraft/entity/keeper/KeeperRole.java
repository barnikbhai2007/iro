package com.wizardingcraft.entity.keeper;

import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.house.House;
import com.wizardingcraft.item.LessonPageItem;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;

import java.util.Optional;

/** What the keepers of Skerrywick do for a living, and what they sell for Glims. */
public enum KeeperRole {
    /** Maren Oake, who also writes down lessons. */
    WANDWRIGHT(1.15F) {
        @Override
        void stock(TradeOfferList offers) {
            offers.add(sells(ModItems.WANDWRIGHTS_BOX, 1, 24));
            offers.add(sells(ModItems.WANDS.get(WandKind.DRIFTWOOD), 1, 10));
            offers.add(sells(ModItems.WANDS.get(WandKind.ASHWOOD), 1, 30));
            offers.add(sells(ModItems.WANDS.get(WandKind.BLACKTHORN), 1, 48));
            for (SpellDefinition spell : SpellCatalog.all()) {
                // Nobody has to buy what everybody knows, and nobody can buy what is forbidden.
                if (!spell.starter() && !spell.forbidden()) {
                    offers.add(sells(LessonPageItem.teaching(spell), 6 + Math.round(Math.max(spell.manaCost(), 2.0F * spell.manaPerSecond()) / 3.0F)));
                }
            }
        }
    },
    /** Captain Ysolde Gannet, who has flown around the Skerry in every weather. */
    BROOMWRIGHT(0.95F) {
        @Override
        void stock(TradeOfferList offers) {
            offers.add(sells(ModItems.BROOMS.get(BroomKind.SANDPIPER), 1, 16));
            offers.add(sells(ModItems.BROOMS.get(BroomKind.STORMPETREL), 1, 40));
            offers.add(sells(ModItems.BROOMS.get(BroomKind.PEREGRINE), 1, 96));
            offers.add(sells(ModItems.FERRY_TOKEN, 1, 4));
            offers.add(sells(ModItems.FLYING_GOGGLES, 1, 6));
            offers.add(sells(ModItems.FLYING_BREECHES, 1, 8));
            offers.add(sells(ModItems.FLYING_BOOTS, 1, 6));
            offers.add(sells(ModItems.STORM_PADDLE, 1, 10));
            offers.add(sells(ModItems.CINDER, 1, 6));
            offers.add(sells(ModItems.THUNDERHEAD, 1, 8));
            offers.add(sells(ModItems.STRAYSTAR, 1, 14));
            for (House house : House.values()) {
                offers.add(sells(ModItems.JERSEYS.get(house), 1, 8));
            }
        }
    },
    /** Tobiah Fenn, master of the stillroom. */
    BREWER(0.78F) {
        @Override
        void stock(TradeOfferList offers) {
            offers.add(sells(ModItems.BREWS.get(Brew.KELPMEND_TONIC), 1, 5));
            offers.add(sells(ModItems.MOONSALT, 4, 3));
            offers.add(sells(ModBlocks.MAGICAL_CAULDRON, 1, 12));
            offers.add(sells(Items.GLASS_BOTTLE, 4, 1));
            offers.add(sells(Items.KELP, 8, 1));
            offers.add(sells(Items.HONEY_BOTTLE, 1, 2));
            offers.add(sells(Items.GLISTERING_MELON_SLICE, 1, 3));
            offers.add(sells(Items.BLAZE_POWDER, 2, 4));
            offers.add(sells(Items.RABBIT_FOOT, 1, 4));
            offers.add(sells(Items.GHAST_TEAR, 1, 6));
            offers.add(sells(Items.FERMENTED_SPIDER_EYE, 1, 3));
            offers.add(sells(Items.PHANTOM_MEMBRANE, 1, 5));
        }
    };

    /** Keepers never run out of anything. */
    private static final int ENDLESS = 1_000_000;

    private final float voice;

    KeeperRole(float voice) {
        this.voice = voice;
    }

    /** How high they speak. */
    public float voice() {
        return voice;
    }

    abstract void stock(TradeOfferList offers);

    public TradeOfferList offers() {
        TradeOfferList offers = new TradeOfferList();
        // Money from ashore is always welcome.
        offers.add(changes(Items.GOLD_INGOT, 1, 3));
        offers.add(changes(Items.EMERALD, 1, 4));
        offers.add(changes(Items.DIAMOND, 1, 16));
        stock(offers);
        return offers;
    }

    private static TradeOffer changes(Item money, int count, int glims) {
        return new TradeOffer(new TradedItem(money, count), new ItemStack(ModItems.GLIM, glims), ENDLESS, 0, 0.0F);
    }

    static TradeOffer sells(ItemConvertible ware, int count, int glims) {
        return sells(new ItemStack(ware, count), glims);
    }

    /** What costs more than a full stack is paid in two. */
    static TradeOffer sells(ItemStack ware, int glims) {
        int stack = ModItems.GLIM.getMaxCount();
        Optional<TradedItem> rest = glims > stack ? Optional.of(new TradedItem(ModItems.GLIM, glims - stack)) : Optional.empty();
        return new TradeOffer(new TradedItem(ModItems.GLIM, Math.min(stack, glims)), rest, ware, ENDLESS, 0, 0.0F);
    }
}
