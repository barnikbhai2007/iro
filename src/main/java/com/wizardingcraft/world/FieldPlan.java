package com.wizardingcraft.world;

import com.wizardingcraft.block.GaleballMastBlock;
import com.wizardingcraft.block.GateBlock;
import com.wizardingcraft.galeball.GaleballField;
import com.wizardingcraft.galeball.Gate;
import com.wizardingcraft.galeball.GateKind;
import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.world.build.Blueprint;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.LightBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.SlabType;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** The drawing of a Galeball field: a striped oval, a mast at each end, a wall with bowls of fire, and four stands. */
public final class FieldPlan {
    /** How far the drawing reaches from its middle, along and across the field. */
    public static final int REACH_ALONG = 54;
    public static final int REACH_ACROSS = GaleballField.STAND_ACROSS + 14;
    private static final int HEADROOM = 32;

    private static final int STRIPE = 7;
    private static final int TURF = -1;
    private static final double LINE = 0.4;
    private static final double PATH = 3.4;
    private static final double WALL = 4.4;
    private static final int KEEPER_RING = 11;
    private static final int GATEWAY = 4;

    // One stand, seen from the field.
    private static final int SIDE = 8;
    private static final int BACK = 10;
    private static final int DECK = GaleballField.FIRST_BENCH_HEIGHT - 1;
    private static final int GALLERY = DECK + GaleballField.BENCH_ROWS - 1;
    private static final int EAVES = 14;

    private FieldPlan() {
    }

    public static Blueprint draw() {
        Blueprint plan = new Blueprint();
        plan.clear(-REACH_ALONG, 0, -REACH_ACROSS, REACH_ALONG, HEADROOM, REACH_ACROSS);
        drawGround(plan);
        drawMarks(plan);
        drawWall(plan);
        drawMast(plan, -GaleballField.MAST);
        drawMast(plan, GaleballField.MAST);
        for (House house : House.values()) {
            BlockPos place = GaleballField.standOf(house);
            BlockRotation turn = place.getZ() > 0 ? BlockRotation.NONE : BlockRotation.CLOCKWISE_180;
            plan.stamp(drawStand(house), place.getX(), 0, place.getZ(), turn);
        }
        plan.stamp(drawGateway(), 0, 0, GaleballField.STAND_ACROSS - 2, BlockRotation.NONE);
        plan.stamp(drawGateway(), 0, 0, -GaleballField.STAND_ACROSS + 2, BlockRotation.CLOCKWISE_180);
        drawLights(plan);
        return plan;
    }

    // The field itself.

    private static boolean isWithin(int x, int z, double margin) {
        return Math.hypot(x / (GaleballField.HALF_LENGTH + margin), z / (GaleballField.HALF_WIDTH + margin)) <= 1.0;
    }

    /** Whether this is the outermost block of an oval. */
    private static boolean isEdge(int x, int z, double margin) {
        return isWithin(x, z, margin) && !(isWithin(x - 1, z, margin) && isWithin(x + 1, z, margin)
                && isWithin(x, z - 1, margin) && isWithin(x, z + 1, margin));
    }

    private static void drawGround(Blueprint plan) {
        BlockState dirt = Blocks.DIRT.getDefaultState();
        for (int x = -REACH_ALONG; x <= REACH_ALONG; x++) {
            for (int z = -REACH_ACROSS; z <= REACH_ACROSS; z++) {
                if (!isWithin(x, z, 6.0) && !isUnderBuilding(x, z)) {
                    continue;
                }
                plan.footing(x, TURF - 1, z, dirt);
                plan.set(x, TURF, z, ground(x, z));
            }
        }
    }

    private static boolean isUnderBuilding(int x, int z) {
        int across = Math.abs(z) - GaleballField.STAND_ACROSS;
        boolean stand = Math.abs(Math.abs(x) - GaleballField.STAND_ALONG) <= SIDE + 2 && across >= -2 && across <= BACK + 4;
        return stand || Math.abs(x) <= GATEWAY + 2 && across >= -5 && across <= 5;
    }

    private static BlockState ground(int x, int z) {
        if (isWithin(x, z, 0.0)) {
            boolean light = Math.floorMod(Math.floorDiv(x + STRIPE / 2, STRIPE), 2) == 0;
            return (light ? ModBlocks.PALE_MOWN_TURF : ModBlocks.MOWN_TURF).getDefaultState();
        }
        if (isWithin(x, z, PATH) || Math.abs(x) <= 2 && !isWithin(x, z, 0.0)) {
            return (speck(x, z) < 3 ? ModBlocks.MOSSY_SALTWORN_BRICKS : ModBlocks.SALTWORN_BRICKS).getDefaultState();
        }
        return Blocks.GRASS_BLOCK.getDefaultState();
    }

    /** From 0 to 15, always the same for the same place. */
    private static int speck(int x, int z) {
        int mixed = x * 734_287 ^ z * 912_271;
        return (mixed ^ mixed >>> 9 ^ mixed >>> 17) & 15;
    }

    private static void drawMarks(Blueprint plan) {
        BlockState white = Blocks.WHITE_CONCRETE.getDefaultState();
        for (int x = -REACH_ALONG; x <= REACH_ALONG; x++) {
            for (int z = -REACH_ACROSS; z <= REACH_ACROSS; z++) {
                boolean keeperRing = isWithin(x, z, 0.0) && isOnRing(Math.abs(x) - GaleballField.MAST, z, KEEPER_RING);
                if (isEdge(x, z, LINE) || keeperRing || isOnRing(x, z, 8) || x == 0 && isWithin(x, z, 0.0) && Math.abs(z) > 8) {
                    plan.set(x, TURF, z, white);
                } else if (isOnRing(x, z, 6) || isOnRing(x, z, 5)) {
                    // A quarter of the ring points to the stand of each House.
                    House house = z >= 0 ? x < 0 ? House.KILN : House.BRIAR : x < 0 ? House.COMET : House.TIDE;
                    plan.set(x, TURF, z, x == 0 || z == 0 ? white : paint(house));
                }
            }
        }
        for (int i = -2; i <= 2; i++) {
            plan.set(i, TURF, 0, ModBlocks.BRASS_PLATING).set(0, TURF, i, ModBlocks.BRASS_PLATING);
        }
        plan.fill(-1, TURF, -1, 1, TURF, 1, ModBlocks.BRASS_PLATING);
        plan.set(0, TURF, 0, Blocks.SEA_LANTERN);
    }

    private static boolean isOnRing(int x, int z, int radius) {
        return Math.round(Math.hypot(x, z)) == radius;
    }

    private static BlockState paint(House house) {
        Block block = switch (house) {
            case KILN -> Blocks.ORANGE_CONCRETE;
            case BRIAR -> Blocks.LIME_CONCRETE;
            case COMET -> Blocks.PURPLE_CONCRETE;
            case TIDE -> Blocks.LIGHT_BLUE_CONCRETE;
        };
        return block.getDefaultState();
    }

    private static BlockState cloth(House house) {
        Block block = switch (house) {
            case KILN -> Blocks.ORANGE_WOOL;
            case BRIAR -> Blocks.LIME_WOOL;
            case COMET -> Blocks.PURPLE_WOOL;
            case TIDE -> Blocks.LIGHT_BLUE_WOOL;
        };
        return block.getDefaultState();
    }

    private static void drawWall(Blueprint plan) {
        for (int x = -REACH_ALONG; x <= REACH_ALONG; x++) {
            for (int z = -REACH_ACROSS; z <= REACH_ACROSS; z++) {
                if (isEdge(x, z, WALL) && Math.abs(x) > GATEWAY) {
                    plan.set(x, 0, z, ModBlocks.LIMEWASH_BRICK_WALL);
                }
            }
        }
        for (BlockPos beacon : GaleballField.drawnBeacons()) {
            int x = beacon.getX();
            int z = beacon.getZ();
            plan.set(x, TURF, z, ModBlocks.SALTWORN_BRICKS).set(x, 0, z, ModBlocks.SALTWORN_BRICKS)
                    .fill(x, 1, z, x, beacon.getY() - 1, z, ModBlocks.LIMEWASH_PILLAR)
                    .set(x, beacon.getY(), z, ModBlocks.BRASS_BRAZIER);
        }
    }

    /** The mast with its three gates on a round stone foot. */
    private static void drawMast(Blueprint plan, int x) {
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                if (Math.abs(i) + Math.abs(j) < 4) {
                    plan.set(x + i, TURF, j, ModBlocks.SALTWORN_BRICKS);
                }
            }
        }
        BlockState mast = ModBlocks.GALEBALL_MAST.getDefaultState();
        plan.fill(x, 0, 0, x, Gate.footOf(GateKind.LOW) - 1, 0, mast).set(x, 0, 0, mast.with(GaleballMastBlock.BASE, true));
        for (GateKind kind : GateKind.values()) {
            int foot = Gate.footOf(kind);
            if (kind != GateKind.LOW) {
                plan.set(x, foot - 1, 0, mast);
            }
            plan.set(x, foot, 0, ModBlocks.GATES.get(kind).getDefaultState().with(GateBlock.AXIS, Direction.Axis.X));
        }
    }

    private static void drawLights(Blueprint plan) {
        BlockState light = Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, 15);
        for (BlockPos place : GaleballField.drawnLights()) {
            if (plan.at(place.getX(), place.getY(), place.getZ()) == null) {
                plan.set(place.getX(), place.getY(), place.getZ(), light);
            }
        }
    }

    // The buildings around it. Their fronts look north, and the first row in front is at z = 0.

    /**
     * One House's stand: a deck on white piers like the end of a harbour pier, four rows of benches that climb to a
     * gallery, a copper roof with a striped awning, and a small lantern tower on top.
     */
    private static Blueprint drawStand(House house) {
        Blueprint plan = new Blueprint();
        drawPiers(plan);
        drawDeck(plan, house);
        drawBenches(plan, house);
        drawBackWall(plan, house);
        drawStairway(plan);
        drawRoof(plan, house);
        drawTower(plan, house);
        drawFloats(plan);
        return plan;
    }

    private static void drawPiers(Blueprint plan) {
        for (int x : new int[] {-SIDE + 1, 0, SIDE - 1}) {
            for (int z : new int[] {2, BACK - 1}) {
                plan.fill(x - 1, 0, z - 1, x + 1, 0, z + 1, ModBlocks.SALTWORN_BRICKS);
                plan.fill(x, 1, z, x, DECK - 1, z, ModBlocks.LIMEWASH_PILLAR);
                for (Direction side : Direction.Type.HORIZONTAL) {
                    plan.set(x + side.getOffsetX(), 1, z + side.getOffsetZ(), stairs(ModBlocks.SALTWORN_BRICK_STAIRS, side.getOpposite(), BlockHalf.BOTTOM));
                    plan.set(x + side.getOffsetX(), DECK - 1, z + side.getOffsetZ(), stairs(ModBlocks.DECK_STAIRS, side.getOpposite(), BlockHalf.TOP));
                }
            }
        }
        // What a harbour leaves lying about under its piers.
        plan.set(-3, 0, 6, ModBlocks.HARBOR_CRATE).set(-4, 0, 6, ModBlocks.HARBOR_CRATE).set(-4, 0, 7, ModBlocks.HARBOR_CRATE)
                .set(-4, 1, 6, ModBlocks.HARBOR_CRATE).set(4, 0, 5, ModBlocks.ROPE_COIL).set(3, 0, 7, ModBlocks.HARBOR_CRATE);
        plan.set(-4, DECK - 1, 5, hangingLamp()).set(4, DECK - 1, 5, hangingLamp());
    }

    private static void drawDeck(Blueprint plan, House house) {
        plan.fill(-SIDE, DECK, 0, SIDE, DECK, BACK, ModBlocks.DECK_PLANKS);
        // A band in the House's colour runs around the edge, with banners hanging from it.
        plan.fill(-SIDE, DECK, 0, SIDE, DECK, 0, paint(house));
        for (int side : new int[] {-SIDE, SIDE}) {
            plan.fill(side, DECK, 0, side, DECK, BACK, paint(house));
        }
        for (int x = -6; x <= 6; x += 3) {
            plan.set(x, DECK, -1, facing(ModBlocks.BANNERS.get(house), Direction.NORTH));
        }
        plan.fill(-SIDE, DECK + 1, 0, SIDE, DECK + 1, 0, ModBlocks.BRASS_RAILING);
    }

    private static void drawBenches(Blueprint plan, House house) {
        for (int row = 0; row < GaleballField.BENCH_ROWS; row++) {
            int bench = GaleballField.FIRST_BENCH_BACK + 2 * row;
            int floor = DECK + row;
            if (row > 0) {
                plan.fill(-SIDE, DECK + 1, bench - 1, SIDE, floor, bench, ModBlocks.DECK_PLANKS);
                // The front of every step shows the House's colour.
                plan.fill(-SIDE, floor, bench - 1, SIDE, floor, bench - 1, cloth(house));
                for (int x = -1; x <= 1; x++) {
                    plan.set(x, floor, bench - 1, stairs(ModBlocks.DECK_STAIRS, Direction.SOUTH, BlockHalf.BOTTOM));
                }
            }
            plan.fill(GaleballField.BENCH_FROM, floor + 1, bench, GaleballField.BENCH_TO, floor + 1, bench, ModBlocks.HALL_BENCH);
            plan.fill(-GaleballField.BENCH_TO, floor + 1, bench, -GaleballField.BENCH_FROM, floor + 1, bench, ModBlocks.HALL_BENCH);
            for (int side : new int[] {-SIDE, SIDE}) {
                plan.fill(side, floor + 1, bench - 1, side, floor + 1, bench, ModBlocks.BRASS_RAILING);
            }
        }
        // The gallery behind the last row.
        plan.fill(-SIDE, DECK + 1, BACK - 1, SIDE, GALLERY, BACK, ModBlocks.DECK_PLANKS);
    }

    private static void drawBackWall(Blueprint plan, House house) {
        int foot = GALLERY + 1;
        int top = EAVES + 3;
        plan.fill(-SIDE, foot, BACK, SIDE, top, BACK, ModBlocks.LIMEWASH);
        for (int x : new int[] {-SIDE, -4, 0, 4, SIDE}) {
            plan.fill(x, foot, BACK, x, top, BACK, ModBlocks.LIMEWASH_PILLAR);
        }
        for (int x : new int[] {-SIDE, SIDE}) {
            plan.fill(x, foot, BACK - 1, x, top, BACK - 1, ModBlocks.LIMEWASH);
        }
        for (int x : new int[] {-6, -2, 2}) {
            plan.fill(x - 1, foot + 2, BACK, x + 1, foot + 3, BACK, ModBlocks.LEADED_SEAGLASS_PANE);
        }
        for (int x : new int[] {-4, 0, 4}) {
            plan.set(x, foot + 3, BACK - 1, facing(ModBlocks.SHIELDS.get(house), Direction.NORTH));
        }
        // The way out to the stairs.
        plan.fill(5, foot, BACK, 7, foot + 2, BACK, Blocks.AIR);
    }

    /** Runs up along the outside of the back wall, from the ground to the gallery. */
    private static void drawStairway(Blueprint plan) {
        BlockState step = stairs(ModBlocks.DECK_STAIRS, Direction.EAST, BlockHalf.BOTTOM);
        for (int height = 0; height <= GALLERY; height++) {
            int x = height - 6;
            for (int z = BACK + 1; z <= BACK + 2; z++) {
                plan.set(x, height, z, step);
                if (height > 0) {
                    plan.set(x, height - 1, z, stairs(ModBlocks.DECK_STAIRS, Direction.WEST, BlockHalf.TOP));
                }
            }
            plan.set(x, height + 1, BACK + 2, ModBlocks.BRASS_RAILING);
        }
        for (int x = GALLERY - 5; x <= SIDE; x++) {
            plan.fill(x, GALLERY, BACK + 1, x, GALLERY, BACK + 2, ModBlocks.DECK_PLANKS);
            plan.set(x, GALLERY + 1, BACK + 2, ModBlocks.BRASS_RAILING);
        }
        plan.set(SIDE, GALLERY + 1, BACK + 1, ModBlocks.BRASS_RAILING);
        plan.fill(SIDE, 1, BACK + 2, SIDE, GALLERY - 1, BACK + 2, ModBlocks.LIMEWASH_PILLAR).set(SIDE, 0, BACK + 2, ModBlocks.SALTWORN_BRICKS);
    }

    private static void drawRoof(Blueprint plan, House house) {
        // It rises by half a block with every step to the back.
        for (int z = 2; z <= BACK + 2; z++) {
            int halves = 2 * EAVES + z - 2;
            BlockState slab = ModBlocks.VERDIGRIS_TILE_SLAB.getDefaultState().with(SlabBlock.TYPE, halves % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP);
            plan.fill(-SIDE - 1, halves / 2, z, SIDE + 1, halves / 2, z, slab);
        }
        plan.fill(-SIDE - 1, EAVES - 1, 1, SIDE + 1, EAVES - 1, 1, facing(ModBlocks.AWNINGS.get(house), Direction.NORTH));
        plan.fill(-SIDE - 1, EAVES - 1, 2, SIDE + 1, EAVES - 1, 2, ModBlocks.DECK_PLANKS);
        for (int x : new int[] {-SIDE, SIDE}) {
            plan.fill(x, DECK + 2, 2, x, EAVES - 2, 2, ModBlocks.LIMEWASH_BRICK_WALL).set(x, DECK + 1, 2, ModBlocks.LIMEWASH_BRICKS);
        }
        for (int x : new int[] {-6, 6}) {
            plan.set(x, EAVES - 2, 2, hangingLamp());
        }
    }

    /** A little lighthouse on the ridge. This is where the fireworks come from. */
    private static void drawTower(Blueprint plan, House house) {
        int foot = EAVES + 3;
        int z = BACK - 1;
        plan.fill(-1, foot, z - 1, 1, foot + 1, z + 1, ModBlocks.LIMEWASH_BRICKS);
        plan.set(0, foot + 1, z - 2, facing(ModBlocks.BANNERS.get(house), Direction.NORTH));
        plan.fill(-2, foot + 2, z - 2, 2, foot + 2, z + 2, ModBlocks.LIMEWASH_BRICK_SLAB);
        plan.fill(-1, foot + 2, z - 1, 1, foot + 2, z + 1, paint(house));
        for (int x : new int[] {-1, 1}) {
            for (int side : new int[] {-1, 1}) {
                plan.fill(x, foot + 3, z + side, x, foot + 4, z + side, ModBlocks.LIMEWASH_BRICK_WALL);
            }
        }
        plan.set(0, foot + 3, z, ModBlocks.BRASS_BRAZIER);
        for (Direction side : Direction.Type.HORIZONTAL) {
            Direction across = side.rotateYClockwise();
            for (int i = -2; i <= 2; i++) {
                plan.set(side.getOffsetX() * 2 + across.getOffsetX() * i, foot + 5, z + side.getOffsetZ() * 2 + across.getOffsetZ() * i,
                        stairs(ModBlocks.VERDIGRIS_TILE_STAIRS, side.getOpposite(), BlockHalf.BOTTOM));
            }
            for (int i = -1; i <= 1; i++) {
                plan.set(side.getOffsetX() + across.getOffsetX() * i, foot + 6, z + side.getOffsetZ() + across.getOffsetZ() * i,
                        stairs(ModBlocks.VERDIGRIS_TILE_STAIRS, side.getOpposite(), BlockHalf.BOTTOM));
            }
        }
        plan.fill(-1, foot + 5, z - 1, 1, foot + 5, z + 1, paint(house));
        plan.set(0, foot + 6, z, ModBlocks.VERDIGRIS_TILES).set(0, foot + 7, z, ModBlocks.VERDIGRIS_TILE_SLAB);
    }

    /** Lanterns that hang in the air all around, on nothing at all. */
    private static void drawFloats(Blueprint plan) {
        int[][] places = {{-11, 10, -1}, {11, 12, 1}, {-10, 16, 6}, {11, 17, 7}, {-4, 21, 5}, {5, 23, 8}, {-12, 7, 7}, {12, 6, 5}, {-7, 25, 11}, {0, 11, -3}, {-5, 13, -4}, {6, 14, -3}};
        for (int[] place : places) {
            plan.set(place[0], place[1], place[2], ModBlocks.GLASS_FLOAT);
        }
    }

    /** The way in, with a ship's bell to start a match and the four House shields. */
    private static Blueprint drawGateway() {
        Blueprint plan = new Blueprint();
        for (int side : new int[] {-1, 1}) {
            plan.fill(side * 3, 0, 0, side * 4, 0, 1, ModBlocks.SALTWORN_BRICKS);
            plan.fill(side * 3, 1, 0, side * 4, 4, 1, ModBlocks.LIMEWASH_BRICKS);
            plan.set(side * 4, 5, -1, ModBlocks.GLASS_FLOAT).set(side * 6, 7, 1, ModBlocks.GLASS_FLOAT);
            plan.set(side * 2, 4, 0, stairs(ModBlocks.DECK_STAIRS, side > 0 ? Direction.EAST : Direction.WEST, BlockHalf.TOP));
            plan.set(side * 2, 4, 1, stairs(ModBlocks.DECK_STAIRS, side > 0 ? Direction.EAST : Direction.WEST, BlockHalf.TOP));
        }
        plan.fill(-1, 4, 0, 1, 4, 1, ModBlocks.DECK_PLANKS);
        plan.fill(-4, 5, 0, 4, 5, 1, ModBlocks.DECK_PLANKS);
        for (int x = -5; x <= 5; x++) {
            plan.set(x, 6, -1, stairs(ModBlocks.VERDIGRIS_TILE_STAIRS, Direction.SOUTH, BlockHalf.BOTTOM));
            plan.set(x, 6, 2, stairs(ModBlocks.VERDIGRIS_TILE_STAIRS, Direction.NORTH, BlockHalf.BOTTOM));
            plan.fill(x, 6, 0, x, 6, 1, ModBlocks.DECK_PLANKS);
            plan.fill(x, 7, 0, x, 7, 1, ModBlocks.VERDIGRIS_TILE_SLAB);
        }
        int x = -3;
        for (House house : House.values()) {
            plan.set(x, 5, -1, facing(ModBlocks.SHIELDS.get(house), Direction.NORTH));
            plan.set(-x, 5, 2, facing(ModBlocks.SHIELDS.get(house), Direction.SOUTH));
            x += 2;
        }
        plan.set(0, GaleballField.BELL_HEIGHT, 0, facing(ModBlocks.SHIP_BELL, Direction.NORTH));
        return plan;
    }

    private static BlockState facing(Block block, Direction front) {
        return block.getDefaultState().with(Properties.HORIZONTAL_FACING, front);
    }

    private static BlockState stairs(Block block, Direction climbs, BlockHalf half) {
        return block.getDefaultState().with(StairsBlock.FACING, climbs).with(StairsBlock.HALF, half);
    }

    private static BlockState hangingLamp() {
        return ModBlocks.BRASS_LAMP.getDefaultState().with(LanternBlock.HANGING, true);
    }
}
