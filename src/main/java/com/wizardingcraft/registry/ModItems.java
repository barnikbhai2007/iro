package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.item.BallItem;
import com.wizardingcraft.item.BroomItem;
import com.wizardingcraft.item.CinderItem;
import com.wizardingcraft.item.LessonPageItem;
import com.wizardingcraft.item.OldFigureheadItem;
import com.wizardingcraft.item.StormPaddleItem;
import com.wizardingcraft.item.WandItem;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.item.WandwrightBoxItem;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Rarity;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** Every item that is not simply a block. */
public final class ModItems {
    public static final Map<WandKind, Item> WANDS = wands();
    public static final Item WANDWRIGHTS_BOX = register("wandwrights_box",
            new WandwrightBoxItem(new Item.Settings().maxCount(16).rarity(Rarity.UNCOMMON)));
    public static final Item LESSON_PAGE = register("lesson_page",
            new LessonPageItem(new Item.Settings().maxCount(16).rarity(Rarity.UNCOMMON)));
    public static final Item OLD_FIGUREHEAD = register("old_figurehead", new OldFigureheadItem(new Item.Settings().maxCount(16)));
    public static final Map<BroomKind, BroomItem> BROOMS = brooms();
    public static final Item CINDER = register("cinder", new CinderItem(new Item.Settings().maxCount(1).fireproof()));
    public static final Item THUNDERHEAD = register("thunderhead", new BallItem<>(ModEntities.THUNDERHEAD, new Item.Settings().maxCount(16)));
    public static final Item STRAYSTAR = register("straystar", new BallItem<>(ModEntities.STRAYSTAR, new Item.Settings().maxCount(16).rarity(Rarity.RARE)));
    public static final Item STORM_PADDLE = register("storm_paddle", new StormPaddleItem(new Item.Settings().maxCount(1)
            .attributeModifiers(StormPaddleItem.createAttributeModifiers())));

    public static final ItemGroup GROUP = Registry.register(Registries.ITEM_GROUP, WizardingCraft.id("main"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.wizardingcraft.main"))
                    .icon(() -> new ItemStack(WANDS.get(WandKind.LODESTAR)))
                    .entries((context, entries) -> fill(entries))
                    .build());

    private ModItems() {
    }

    /** Loads this class, so everything above exists before the registries are frozen. */
    public static void register() {
        WizardingCraft.LOGGER.debug("Registered {} wands and all other items", WANDS.size());
    }

    private static void fill(ItemGroup.Entries entries) {
        WANDS.values().forEach(entries::add);
        entries.add(WANDWRIGHTS_BOX);
        entries.add(OLD_FIGUREHEAD);
        BROOMS.values().forEach(entries::add);
        entries.add(CINDER);
        entries.add(THUNDERHEAD);
        entries.add(STRAYSTAR);
        entries.add(STORM_PADDLE);
        for (SpellDefinition spell : SpellCatalog.all()) {
            entries.add(LessonPageItem.teaching(spell));
        }
        for (Block block : Registries.BLOCK) {
            if (WizardingCraft.MOD_ID.equals(Registries.BLOCK.getId(block).getNamespace()) && block.asItem() != Items.AIR) {
                entries.add(block);
            }
        }
    }

    private static Map<WandKind, Item> wands() {
        Map<WandKind, Item> wands = new EnumMap<>(WandKind.class);
        for (WandKind kind : WandKind.values()) {
            wands.put(kind, register(kind.id() + "_wand", new WandItem(kind, new Item.Settings())));
        }
        return Collections.unmodifiableMap(wands);
    }

    private static Map<BroomKind, BroomItem> brooms() {
        Map<BroomKind, BroomItem> brooms = new EnumMap<>(BroomKind.class);
        for (BroomKind kind : BroomKind.values()) {
            brooms.put(kind, register(kind.asString() + "_broom", new BroomItem(kind, new Item.Settings().maxCount(1).rarity(
                    kind == BroomKind.PEREGRINE ? Rarity.RARE : Rarity.COMMON))));
        }
        return Collections.unmodifiableMap(brooms);
    }

    private static <T extends Item> T register(String name, T item) {
        return Registry.register(Registries.ITEM, WizardingCraft.id(name), item);
    }
}
