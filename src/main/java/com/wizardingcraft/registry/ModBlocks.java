package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.block.ArmchairBlock;
import com.wizardingcraft.block.BenchBlock;
import com.wizardingcraft.block.BrassLampBlock;
import com.wizardingcraft.block.BrassTelescopeBlock;
import com.wizardingcraft.block.BrazierBlock;
import com.wizardingcraft.block.ClockworkStairBlock;
import com.wizardingcraft.block.CormorantLecternBlock;
import com.wizardingcraft.block.DousedLightBlock;
import com.wizardingcraft.block.FacingPropBlock;
import com.wizardingcraft.block.FeastPlatterBlock;
import com.wizardingcraft.block.GaleballMastBlock;
import com.wizardingcraft.block.GateBlock;
import com.wizardingcraft.block.GlassFloatBlock;
import com.wizardingcraft.block.GlimlightBlock;
import com.wizardingcraft.block.GreatLampBlock;
import com.wizardingcraft.block.HarborCrateBlock;
import com.wizardingcraft.block.HeatherBlock;
import com.wizardingcraft.block.HouseBannerBlock;
import com.wizardingcraft.block.HouseDoorBlock;
import com.wizardingcraft.block.KindlingLanternBlock;
import com.wizardingcraft.block.MagicalCauldronBlock;
import com.wizardingcraft.block.PropBlock;
import com.wizardingcraft.block.RimeIceBlock;
import com.wizardingcraft.block.RunBlock;
import com.wizardingcraft.block.ShipBellBlock;
import com.wizardingcraft.block.Support;
import com.wizardingcraft.block.TideColumnBlock;
import com.wizardingcraft.block.TidegateStoneBlock;
import com.wizardingcraft.block.TidegateVeilBlock;
import com.wizardingcraft.block.TideglassBlock;
import com.wizardingcraft.block.TidewellBlock;
import com.wizardingcraft.block.WicklightBlock;
import com.wizardingcraft.galeball.GateKind;
import com.wizardingcraft.house.House;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/** Every block of the mod, each with an item to place it. */
public final class ModBlocks {
    // Walls, roofs and floors.
    public static final Block LIMEWASH = register("limewash", new Block(plaster()));
    public static final Block LIMEWASH_BRICKS = register("limewash_bricks", new Block(limewash()));
    public static final Block MOSSY_LIMEWASH_BRICKS = register("mossy_limewash_bricks", new Block(limewash()));
    public static final Block CRACKED_LIMEWASH_BRICKS = register("cracked_limewash_bricks", new Block(limewash()));
    public static final Block CARVED_LIMEWASH = register("carved_limewash", new Block(limewash()));
    public static final Block LIMEWASH_PILLAR = register("limewash_pillar", new PillarBlock(limewash()));
    public static final Block LIMEWASH_BRICK_STAIRS = register("limewash_brick_stairs", stairs(LIMEWASH_BRICKS));
    public static final Block LIMEWASH_BRICK_SLAB = register("limewash_brick_slab", new SlabBlock(limewash()));
    public static final Block LIMEWASH_BRICK_WALL = register("limewash_brick_wall", new WallBlock(limewash().solid()));
    public static final Block SALTWORN_BRICKS = register("saltworn_bricks", new Block(saltworn()));
    public static final Block MOSSY_SALTWORN_BRICKS = register("mossy_saltworn_bricks", new Block(saltworn()));
    public static final Block SALTWORN_BRICK_STAIRS = register("saltworn_brick_stairs", stairs(SALTWORN_BRICKS));
    public static final Block SALTWORN_BRICK_SLAB = register("saltworn_brick_slab", new SlabBlock(saltworn()));
    public static final Block SALTWORN_BRICK_WALL = register("saltworn_brick_wall", new WallBlock(saltworn().solid()));
    public static final Block VERDIGRIS_TILES = register("verdigris_tiles", new Block(verdigris()));
    public static final Block VERDIGRIS_TILE_STAIRS = register("verdigris_tile_stairs", stairs(VERDIGRIS_TILES));
    public static final Block VERDIGRIS_TILE_SLAB = register("verdigris_tile_slab", new SlabBlock(verdigris()));
    public static final Block HARBOR_TILES = register("harbor_tiles", new Block(slate()));
    public static final Block HARBOR_TILE_STAIRS = register("harbor_tile_stairs", stairs(HARBOR_TILES));
    public static final Block HARBOR_TILE_SLAB = register("harbor_tile_slab", new SlabBlock(slate()));
    public static final Block DECK_PLANKS = register("deck_planks", new Block(timber()));
    public static final Block DECK_STAIRS = register("deck_stairs", stairs(DECK_PLANKS));
    public static final Block DECK_SLAB = register("deck_slab", new SlabBlock(timber()));
    public static final Block BRASS_PLATING = register("brass_plating", new Block(brass()));
    public static final Block BRASS_RAILING = register("brass_railing", new FenceBlock(brass().nonOpaque()));
    public static final Block LEADED_SEAGLASS = register("leaded_seaglass", new TransparentBlock(seaglass()
            .allowsSpawning((state, world, pos, type) -> false).solidBlock((state, world, pos) -> false)
            .suffocates((state, world, pos) -> false).blockVision((state, world, pos) -> false)));
    public static final Block LEADED_SEAGLASS_PANE = register("leaded_seaglass_pane", new PaneBlock(seaglass()));
    public static final Block TIDEGLASS = register("tideglass", new TideglassBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.TERRACOTTA_BLUE).instrument(NoteBlockInstrument.HAT).strength(0.6F)
            .sounds(BlockSoundGroup.GLASS).luminance(state -> 7)));
    public static final Block HEATHER = register("heather", new HeatherBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE).noCollision().breakInstantly().sounds(BlockSoundGroup.GRASS)
            .offset(AbstractBlock.OffsetType.XZ).pistonBehavior(PistonBehavior.DESTROY).burnable()));

    // Lights.
    public static final Block GLASS_FLOAT = register("glass_float", new GlassFloatBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.BRIGHT_TEAL).strength(0.3F).sounds(BlockSoundGroup.GLASS).luminance(state -> 14).nonOpaque().noCollision()));
    public static final Block BRASS_BRAZIER = register("brass_brazier", new BrazierBlock(
            VoxelShapes.union(cuboid(3, 0, 3, 13, 2, 13), cuboid(6, 2, 6, 10, 6, 10), cuboid(1, 6, 1, 15, 12, 15)), brass().nonOpaque().luminance(BrazierBlock::luminance)));
    public static final Block BRASS_LAMP = register("brass_lamp", new BrassLampBlock(brass().nonOpaque().solid()
            .sounds(BlockSoundGroup.LANTERN).luminance(state -> 15).pistonBehavior(PistonBehavior.DESTROY)));

    /** Has no item: it only exists while somebody holds a Wicklight up. */
    public static final Block WICKLIGHT = Registry.register(Registries.BLOCK, WizardingCraft.id("wicklight"), new WicklightBlock(
            AbstractBlock.Settings.create().replaceable().strength(-1.0F, 3_600_000.0F).dropsNothing().nonOpaque().noCollision()
                    .luminance(state -> 15).pistonBehavior(PistonBehavior.DESTROY)));

    /** Has no item either: it is only ever water for the time being. */
    public static final Block RIME_ICE = Registry.register(Registries.BLOCK, WizardingCraft.id("rime_ice"), new RimeIceBlock(
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_PURPLE).slipperiness(0.8F).strength(0.5F).sounds(BlockSoundGroup.GLASS)
                    .dropsNothing().nonOpaque().allowsSpawning((state, world, pos, type) -> false).solidBlock((state, world, pos) -> false)));

    // Furniture.
    public static final Block HALL_TABLE = register("hall_table", new RunBlock(cuboid(0, 0, 1, 16, 16, 15), timber().nonOpaque()));
    public static final Block HALL_BENCH = register("hall_bench", new BenchBlock(cuboid(0, 0, 3, 16, 9, 13), timber().nonOpaque()));
    public static final Block PLACE_SETTING = register("place_setting", new FacingPropBlock(cuboid(1, 0, 3, 15, 5, 13), Support.NONE,
            brass().strength(0.2F).nonOpaque().noCollision().luminance(state -> 3)));
    public static final Block FEAST_PLATTER = register("feast_platter", new FeastPlatterBlock(brass().strength(0.2F).nonOpaque().noCollision()));
    public static final Block STILLROOM_SHELF = register("stillroom_shelf", new FacingPropBlock(cuboid(0, 0, 9, 16, 16, 16), Support.NONE,
            timber().nonOpaque().luminance(state -> 6)));
    public static final Block HERB_RACK = register("herb_rack", new FacingPropBlock(cuboid(1, 2, 6, 15, 16, 10), Support.CEILING,
            timber().strength(0.4F).nonOpaque().noCollision()));
    public static final Block SHIP_BELL = register("ship_bell", new ShipBellBlock(brass().nonOpaque()));
    public static final Block ROPE_COIL = register("rope_coil", new PropBlock(cuboid(1, 0, 1, 15, 5, 15),
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(0.4F).sounds(BlockSoundGroup.WOOL).nonOpaque().burnable()));
    public static final Block HARBOR_CRATE = register("harbor_crate", new HarborCrateBlock(timber().nonOpaque()));

    // Things in House colours.
    public static final Map<House, Block> SHIELDS = perHouse("shield", house -> new FacingPropBlock(cuboid(0, 0, 13, 16, 16, 16),
            Support.WALL, brass().mapColor(mapColor(house)).nonOpaque()));
    public static final Map<House, Block> BANNERS = perHouse("banner", house -> new HouseBannerBlock(house, AbstractBlock.Settings.create()
            .mapColor(mapColor(house)).strength(0.8F).sounds(BlockSoundGroup.WOOL).nonOpaque().noCollision().burnable()));
    public static final Map<House, Block> ARMCHAIRS = perHouse("armchair", house -> new ArmchairBlock(
            VoxelShapes.union(cuboid(1, 0, 1, 15, 8, 15), cuboid(1, 8, 12, 15, 20, 15), cuboid(1, 8, 1, 4, 12, 12), cuboid(12, 8, 1, 15, 12, 12)),
            AbstractBlock.Settings.create().mapColor(mapColor(house)).strength(1.0F).sounds(BlockSoundGroup.WOOD).nonOpaque().burnable()));
    public static final Map<House, Block> AWNINGS = perHouse("awning", house -> new FacingPropBlock(
            VoxelShapes.union(cuboid(0, 9, 8, 16, 14, 16), cuboid(0, 2, 0, 16, 9, 8)), Support.NONE,
            AbstractBlock.Settings.create().mapColor(mapColor(house)).strength(0.8F).sounds(BlockSoundGroup.WOOL).nonOpaque().burnable()));

    public static final Map<House, Block> TIDE_COLUMNS = perHouse("tide_column", house -> new TideColumnBlock(house,
            brass().mapColor(mapColor(house)).nonOpaque().luminance(state -> 9)));
    public static final Map<House, Block> HOUSE_DOORS = perHouse("door", house -> new HouseDoorBlock(house, AbstractBlock.Settings.create()
            .mapColor(mapColor(house)).strength(4.0F, 1_200.0F).sounds(BlockSoundGroup.COPPER).nonOpaque().luminance(state -> 7)));

    // What the academy lives on.
    public static final Block KINDLING_PEDESTAL = register("kindling_pedestal", new PropBlock(
            VoxelShapes.union(cuboid(1, 0, 1, 15, 3, 15), cuboid(4, 3, 4, 12, 12, 12), cuboid(1, 12, 1, 15, 16, 15)),
            limewash().nonOpaque().luminance(state -> 7)));
    public static final Block KINDLING_LANTERN = register("kindling_lantern", new KindlingLanternBlock(brass().nonOpaque().luminance(state -> 14)),
            new Item.Settings().maxCount(1).equipmentSlot((wearer, lantern) -> EquipmentSlot.HEAD));
    public static final Block CORMORANT_LECTERN = register("cormorant_lectern", new CormorantLecternBlock(brass().nonOpaque()));
    public static final Block BRASS_TELESCOPE = register("brass_telescope", new BrassTelescopeBlock(brass().nonOpaque()));
    public static final Block CLOCKWORK_STAIR = register("clockwork_stair", new ClockworkStairBlock(brass().nonOpaque().luminance(state -> 10)));
    public static final Block GREAT_LAMP = register("great_lamp", new GreatLampBlock(brass().nonOpaque().luminance(state -> 15)));
    public static final Block TIDEGATE_STONE = register("tidegate_stone", new TidegateStoneBlock(limewash().nonOpaque()
            .luminance(state -> state.get(TidegateStoneBlock.LIT) ? 9 : 0)));
    public static final Block TIDEGATE_VEIL = Registry.register(Registries.BLOCK, WizardingCraft.id("tidegate_veil"), new TidegateVeilBlock(
            AbstractBlock.Settings.create().mapColor(MapColor.BRIGHT_TEAL).noCollision().strength(-1.0F).sounds(BlockSoundGroup.GLASS)
                    .luminance(state -> 11).nonOpaque().dropsNothing().pistonBehavior(PistonBehavior.BLOCK)));

    // Brewing, travel and stolen light.
    public static final Block MAGICAL_CAULDRON = register("magical_cauldron", new MagicalCauldronBlock(AbstractBlock.Settings.create().mapColor(MapColor.STONE_GRAY)
            .requiresTool().strength(2.0F, 6.0F).sounds(BlockSoundGroup.NETHERITE).nonOpaque()
            .luminance(state -> state.get(MagicalCauldronBlock.CONTENTS) == MagicalCauldronBlock.Contents.BREW ? 11 : 0)));
    public static final Block TIDEWELL = register("tidewell", new TidewellBlock(saltworn().nonOpaque().luminance(state -> state.get(TidewellBlock.LIT) ? 13 : 0)));
    /** Neither of these has an item: one is a lamp that has gone out, the other a light without a lamp. */
    public static final Block DOUSED_LIGHT = Registry.register(Registries.BLOCK, WizardingCraft.id("doused_light"), new DousedLightBlock(
            AbstractBlock.Settings.create().strength(0.3F).sounds(BlockSoundGroup.LANTERN).dropsNothing().nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
    public static final Block GLIMLIGHT = Registry.register(Registries.BLOCK, WizardingCraft.id("glimlight"), new GlimlightBlock(
            AbstractBlock.Settings.create().replaceable().strength(-1.0F, 3_600_000.0F).dropsNothing().nonOpaque().noCollision()
                    .luminance(state -> 15).pistonBehavior(PistonBehavior.DESTROY)));

    // The match field.
    public static final Block MOWN_TURF = register("mown_turf", new Block(turf()));
    public static final Block PALE_MOWN_TURF = register("pale_mown_turf", new Block(turf().mapColor(MapColor.LIME)));
    public static final Block GALEBALL_MAST = register("galeball_mast", new GaleballMastBlock(verdigris().nonOpaque()));
    public static final Map<GateKind, Block> GATES = gates();

    private ModBlocks() {
    }

    /** Loads this class, so everything above exists before the registries are frozen. */
    public static void register() {
        WizardingCraft.LOGGER.debug("Registered {} House shields and all other blocks", SHIELDS.size());
    }

    static <T extends Block> T register(String name, T block) {
        return register(name, block, new Item.Settings());
    }

    private static <T extends Block> T register(String name, T block, Item.Settings settings) {
        Registry.register(Registries.BLOCK, WizardingCraft.id(name), block);
        BlockItem item = new BlockItem(block, settings);
        Registry.register(Registries.ITEM, WizardingCraft.id(name), item);
        item.appendBlocks(Item.BLOCK_ITEMS, item);
        return block;
    }

    private static Map<House, Block> perHouse(String kind, Function<House, Block> make) {
        Map<House, Block> blocks = new EnumMap<>(House.class);
        for (House house : House.values()) {
            blocks.put(house, register(house.asString() + "_" + kind, make.apply(house)));
        }
        return Collections.unmodifiableMap(blocks);
    }

    private static Map<GateKind, Block> gates() {
        Map<GateKind, Block> gates = new EnumMap<>(GateKind.class);
        for (GateKind kind : GateKind.values()) {
            gates.put(kind, register(kind.asString(), new GateBlock(kind, brass().nonOpaque().luminance(state -> 8))));
        }
        return Collections.unmodifiableMap(gates);
    }

    private static Block stairs(Block base) {
        return new StairsBlock(base.getDefaultState(), AbstractBlock.Settings.copy(base));
    }

    private static VoxelShape cuboid(double x0, double y0, double z0, double x1, double y1, double z1) {
        return Block.createCuboidShape(x0, y0, z0, x1, y1, z1);
    }

    private static MapColor mapColor(House house) {
        return switch (house) {
            case KILN -> MapColor.ORANGE;
            case BRIAR -> MapColor.LIME;
            case COMET -> MapColor.PURPLE;
            case TIDE -> MapColor.LIGHT_BLUE;
        };
    }

    private static AbstractBlock.Settings plaster() {
        return AbstractBlock.Settings.create().mapColor(MapColor.OFF_WHITE).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresTool().strength(1.25F, 6.0F).sounds(BlockSoundGroup.CALCITE);
    }

    private static AbstractBlock.Settings limewash() {
        return plaster().strength(1.5F, 6.0F).sounds(BlockSoundGroup.STONE);
    }

    private static AbstractBlock.Settings saltworn() {
        return limewash().mapColor(MapColor.STONE_GRAY);
    }

    private static AbstractBlock.Settings slate() {
        return limewash().mapColor(MapColor.DEEPSLATE_GRAY).strength(2.0F, 6.0F).sounds(BlockSoundGroup.DEEPSLATE_TILES);
    }

    private static AbstractBlock.Settings verdigris() {
        return AbstractBlock.Settings.create().mapColor(MapColor.DARK_AQUA).requiresTool().strength(2.5F, 6.0F).sounds(BlockSoundGroup.COPPER);
    }

    private static AbstractBlock.Settings brass() {
        return verdigris().mapColor(MapColor.GOLD);
    }

    private static AbstractBlock.Settings turf() {
        return AbstractBlock.Settings.create().mapColor(MapColor.PALE_GREEN).strength(0.6F).sounds(BlockSoundGroup.GRASS);
    }

    private static AbstractBlock.Settings timber() {
        return AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_BROWN).instrument(NoteBlockInstrument.BASS)
                .strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable();
    }

    private static AbstractBlock.Settings seaglass() {
        return AbstractBlock.Settings.create().mapColor(MapColor.BRIGHT_TEAL).instrument(NoteBlockInstrument.HAT)
                .strength(0.4F).sounds(BlockSoundGroup.GLASS).nonOpaque();
    }
}
