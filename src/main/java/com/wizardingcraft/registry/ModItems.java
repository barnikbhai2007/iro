package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.house.House;
import com.wizardingcraft.house.HouseClothes;
import com.wizardingcraft.item.BallItem;
import com.wizardingcraft.item.BrewItem;
import com.wizardingcraft.item.BroomItem;
import com.wizardingcraft.item.CinderItem;
import com.wizardingcraft.item.FerryTokenItem;
import com.wizardingcraft.item.LessonPageItem;
import com.wizardingcraft.item.OldFigureheadItem;
import com.wizardingcraft.item.StormPaddleItem;
import com.wizardingcraft.item.ThrownBrewItem;
import com.wizardingcraft.item.WandItem;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.item.WandwrightBoxItem;
import com.wizardingcraft.item.artifact.EbbglassItem;
import com.wizardingcraft.item.artifact.FogweaveMantleItem;
import com.wizardingcraft.item.artifact.GlimjarItem;
import com.wizardingcraft.item.artifact.MoonsaltItem;
import com.wizardingcraft.item.artifact.SoundingsChartItem;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.Block;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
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

    // Clothes.
    public static final Map<House, Map<ArmorItem.Type, Item>> ROBES = robes();
    public static final Map<House, Item> JERSEYS = jerseys();
    private static final RegistryEntry<ArmorMaterial> FLYING = HouseClothes.material("flying");
    public static final Item FLYING_GOGGLES = register("flying_goggles",
            new ArmorItem(FLYING, ArmorItem.Type.HELMET, HouseClothes.uniformSettings(ArmorItem.Type.HELMET)));
    public static final Item FLYING_BREECHES = register("flying_breeches",
            new ArmorItem(FLYING, ArmorItem.Type.LEGGINGS, HouseClothes.uniformSettings(ArmorItem.Type.LEGGINGS)));
    public static final Item FLYING_BOOTS = register("flying_boots",
            new ArmorItem(FLYING, ArmorItem.Type.BOOTS, HouseClothes.uniformSettings(ArmorItem.Type.BOOTS)));

    public static final Item FOGWEAVE_MANTLE = register("fogweave_mantle", new FogweaveMantleItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC)));
    public static final Item SOUNDINGS_CHART = register("soundings_chart", new SoundingsChartItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE)));
    public static final Item EBBGLASS = register("ebbglass", new EbbglassItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC)));
    public static final Item GLIMJAR = register("glimjar", new GlimjarItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE)));
    public static final Item MOONSALT = register("moonsalt", new MoonsaltItem(new Item.Settings()));
    public static final Map<Brew, Item> BREWS = brews();

    // What wands, brooms and artifacts are made of.
    public static final Item HEATHER_STRAW = register("heather_straw", new Item(new Item.Settings()));
    public static final Item FOGTHREAD = register("fogthread", new Item(new Item.Settings()));
    public static final Item STAR_SPLINTER = register("star_splinter", new Item(new Item.Settings().rarity(Rarity.RARE)));
    public static final Item SALTWYRM_FANG = register("saltwyrm_fang", new Item(new Item.Settings().rarity(Rarity.RARE)));

    /** The coin of Wickmarket: a pearl in a brass rim. */
    public static final Item GLIM = register("glim", new Item(new Item.Settings()));
    public static final Item FERRY_TOKEN = register("ferry_token", new FerryTokenItem(new Item.Settings().maxCount(16)));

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
        for (House house : House.values()) {
            ROBES.get(house).values().forEach(entries::add);
            entries.add(JERSEYS.get(house));
        }
        entries.add(FLYING_GOGGLES);
        entries.add(FLYING_BREECHES);
        entries.add(FLYING_BOOTS);
        for (Item artifact : new Item[]{FOGWEAVE_MANTLE, SOUNDINGS_CHART, EBBGLASS, GLIMJAR, MOONSALT}) {
            entries.add(artifact);
        }
        BREWS.values().forEach(entries::add);
        for (Item material : new Item[]{HEATHER_STRAW, FOGTHREAD, STAR_SPLINTER, SALTWYRM_FANG}) {
            entries.add(material);
        }
        entries.add(GLIM);
        entries.add(FERRY_TOKEN);
        for (SpellDefinition spell : SpellCatalog.all()) {
            entries.add(LessonPageItem.teaching(spell));
        }
        for (Block block : Registries.BLOCK) {
            if (WizardingCraft.MOD_ID.equals(Registries.BLOCK.getId(block).getNamespace()) && block.asItem() != Items.AIR) {
                entries.add(block);
            }
        }
    }

    private static Map<House, Map<ArmorItem.Type, Item>> robes() {
        Map<House, Map<ArmorItem.Type, Item>> robes = new EnumMap<>(House.class);
        for (House house : House.values()) {
            RegistryEntry<ArmorMaterial> cloth = HouseClothes.material(house.asString());
            Map<ArmorItem.Type, Item> set = new EnumMap<>(ArmorItem.Type.class);
            HouseClothes.PIECES.forEach((type, name) -> set.put(type, register(house.asString() + "_" + name,
                    new HouseClothes.HouseClothesItem(house, cloth, type, HouseClothes.robeSettings(type)))));
            robes.put(house, Collections.unmodifiableMap(set));
        }
        return Collections.unmodifiableMap(robes);
    }

    private static Map<House, Item> jerseys() {
        Map<House, Item> jerseys = new EnumMap<>(House.class);
        for (House house : House.values()) {
            jerseys.put(house, register(house.asString() + "_jersey", new HouseClothes.HouseClothesItem(house,
                    HouseClothes.material(house.asString() + "_jersey"), ArmorItem.Type.CHESTPLATE, HouseClothes.uniformSettings(ArmorItem.Type.CHESTPLATE))));
        }
        return Collections.unmodifiableMap(jerseys);
    }

    private static Map<Brew, Item> brews() {
        Map<Brew, Item> brews = new EnumMap<>(Brew.class);
        for (Brew brew : Brew.values()) {
            Item.Settings settings = new Item.Settings().maxCount(16);
            brews.put(brew, register(brew.asString(), brew.isThrown() ? new ThrownBrewItem(brew, settings) : new BrewItem(brew, settings)));
        }
        return Collections.unmodifiableMap(brews);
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
