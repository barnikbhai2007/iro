package com.wizardingcraft.world.market;

import com.wizardingcraft.block.TidegateStoneBlock;
import com.wizardingcraft.block.TidegateVeilBlock;
import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Mason;
import com.wizardingcraft.world.market.ShopPlan.Roof;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CandleBlock;
import net.minecraft.block.SeaPickleBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import static com.wizardingcraft.world.build.Mason.beam;
import static com.wizardingcraft.world.build.Mason.facing;
import static com.wizardingcraft.world.build.Mason.stairs;

/**
 * The Wickmarket: a harbour street of eight narrow shops around a square. In the north it ends at the sea with a Tidegate, in the
 * south at the causeway of the academy. The first layer above its paving is 0.
 */
public final class WickmarketPlan {
    public static final int SEA_END = -37;
    public static final int LAND_END = 31;
    public static final int HALF_WIDTH = 21;
    /** Beside the lamp on the square, with the academy ahead. */
    public static final BlockPos ARRIVAL = new BlockPos(0, 0, 6);
    /** From the paving down to the water of a harbour. */
    public static final int WATER = -4;
    public static final BlockPos WELL = new BlockPos(-5, 0, 4);

    /** From the middle of the street to the front doors. */
    private static final int DOORS = 7;
    private static final int STREET = 5;
    private static final double SQUARE = 8.4;
    private static final int GATE = SEA_END + 4;
    private static final int CORNER = 4;

    private WickmarketPlan() {
    }

    /** @param atSea whether there is water around it for boats */
    public static Blueprint draw(boolean atSea) {
        Blueprint plan = new Blueprint();
        plan.clear(-HALF_WIDTH, 0, SEA_END, HALF_WIDTH, 24, LAND_END);
        drawQuay(plan);
        drawShops(plan);
        drawHarborLight(plan);
        drawStalls(plan);
        drawStreet(plan);
        drawTidegate(plan);
        drawEdge(plan);
        plan.set(WELL.getX(), WELL.getY(), WELL.getZ(), ModBlocks.TIDEWELL);
        if (atSea) {
            drawBoat(plan, HALF_WIDTH + 4, 4, House.TIDE);
            drawBoat(plan, -HALF_WIDTH - 4, -10, House.KILN);
            drawBoat(plan, -HALF_WIDTH - 4, 18, House.BRIAR);
        }
        return plan;
    }

    /** How far a place is outside the paving. Its corners are cut off. */
    public static double outside(double x, double z) {
        double dx = Math.abs(x) - HALF_WIDTH;
        double dz = Math.max(SEA_END - z, z - LAND_END);
        double corner = (dx + dz + CORNER) / Math.sqrt(2.0);
        return Math.max(Math.max(dx, dz), corner);
    }

    private static boolean isPaved(int x, int z) {
        return outside(x, z) <= 0.0;
    }

    private static boolean isRim(int x, int z) {
        return isPaved(x, z) && !(isPaved(x - 1, z) && isPaved(x + 1, z) && isPaved(x, z - 1) && isPaved(x, z + 1));
    }

    private static void drawQuay(Blueprint plan) {
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = SEA_END; z <= LAND_END; z++) {
                if (!isPaved(x, z)) {
                    continue;
                }
                boolean rim = isRim(x, z);
                plan.set(x, -1, z, rim ? ModBlocks.LIMEWASH_BRICKS : paving(x, z));
                plan.footing(x, -2, z, (rim ? ModBlocks.SALTWORN_BRICKS : Blocks.STONE).getDefaultState());
            }
        }
    }

    /** Slate along the street, and a compass rose of brass on the square. */
    private static Block paving(int x, int z) {
        double middle = Math.hypot(x, z);
        if (middle <= SQUARE) {
            double off = Mason.apart(Math.round(Mason.bearing(x, z) / 45.0) * 45.0, Mason.bearing(x, z));
            boolean main = Math.round(Mason.bearing(x, z) / 45.0) % 2 == 0;
            double away = Math.toRadians(off) * middle;
            if (middle > SQUARE - 1.2) {
                return ModBlocks.SALTWORN_BRICKS;
            }
            if (away < 0.7 && middle < (main ? 6.6 : 4.6)) {
                return main ? ModBlocks.BRASS_PLATING : ModBlocks.DECK_PLANKS;
            }
            return middle > 5.4 && middle <= 6.2 ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.HARBOR_TILES;
        }
        int out = Math.abs(x);
        if (out == STREET || out < STREET && Math.floorMod(z, 6) == 0) {
            return ModBlocks.SALTWORN_BRICKS;
        }
        return out < STREET ? ModBlocks.HARBOR_TILES : Mason.speck(x, 0, z) < 3 ? ModBlocks.HARBOR_TILES : Mason.weathered(x, 0, z);
    }

    private static void drawShops(Blueprint plan) {
        // The two that everybody needs stand at the square.
        stand(plan, -1, 13, open -> new ShopPlan("wands", House.COMET, Roof.HULL, 2, ModBlocks.LIMEWASH, open, Wares::wands));
        stand(plan, 1, 13, open -> new ShopPlan("brooms", House.TIDE, Roof.TURRET, 1, Blocks.WARPED_PLANKS, open, Wares::brooms));
        stand(plan, -1, 24, open -> new ShopPlan("robes", House.BRIAR, Roof.GABLE, 1, Blocks.CHERRY_PLANKS, open, Wares::robes));
        stand(plan, 1, 24, open -> new ShopPlan("tea", House.KILN, Roof.EAVES, 2, Blocks.BAMBOO_PLANKS, open, Wares::tea));
        stand(plan, -1, -13, open -> new ShopPlan("books", House.TIDE, Roof.TURRET, 2, Blocks.BIRCH_PLANKS, open, Wares::books));
        stand(plan, 1, -13, open -> new ShopPlan("sweets", House.COMET, Roof.GABLE, 1, Blocks.CHERRY_PLANKS, open, Wares::sweets));
        stand(plan, -1, -24, open -> new ShopPlan("post", House.KILN, Roof.EAVES, 1, Blocks.BAMBOO_PLANKS, open, Wares::post));
        stand(plan, 1, -24, open -> new ShopPlan("herbs", House.BRIAR, Roof.HULL, 1, ModBlocks.LIMEWASH, open, Wares::herbs));
    }

    @FunctionalInterface
    private interface Drawing {
        ShopPlan with(int openSide);
    }

    /** Puts a house beside the street with its door to it. */
    private static void stand(Blueprint plan, int side, int z, Drawing shop) {
        // The neighbour is always on the side away from the square or from the end of the street.
        int towardsSquare = -Integer.signum(z);
        boolean first = Math.abs(z) < 20;
        int open = first ? towardsSquare : -towardsSquare;
        // On the right-hand side the houses are turned the other way round.
        BlockRotation turn = side > 0 ? BlockRotation.COUNTERCLOCKWISE_90 : BlockRotation.CLOCKWISE_90;
        plan.stamp(shop.with(side > 0 ? -open : open).draw(), side * DOORS, 0, z, turn);
    }

    /** A lamp post with four arms, and a fire on top that shows ships the way in. */
    private static void drawHarborLight(Blueprint plan) {
        Mason.disc(1.5, (x, z, distance) -> plan.set(x, 0, z, ModBlocks.LIMEWASH_BRICKS));
        for (Direction side : Direction.Type.HORIZONTAL) {
            int i = side.getOffsetX();
            int j = side.getOffsetZ();
            plan.fill(2 * i - Math.abs(j), 0, 2 * j - Math.abs(i), 2 * i + Math.abs(j), 0, 2 * j + Math.abs(i), stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, side.getOpposite()));
            plan.set(i, 1, j, stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, side.getOpposite())).set(i, 7, j, stairs(ModBlocks.DECK_STAIRS, side.getOpposite(), BlockHalf.TOP))
                    .set(2 * i, 7, 2 * j, Mason.highSlab(ModBlocks.DECK_SLAB)).set(2 * i, 6, 2 * j, Mason.hangingLamp());
        }
        plan.fill(0, 1, 0, 0, 7, 0, ModBlocks.LIMEWASH_PILLAR).set(0, 8, 0, ModBlocks.BRASS_PLATING).set(0, 9, 0, ModBlocks.BRASS_BRAZIER);
    }

    private static void drawStalls(Blueprint plan) {
        Blueprint flowers = drawStall(House.BRIAR);
        flowers.set(-1, 1, 0, Blocks.POTTED_PINK_TULIP).set(0, 1, 0, Blocks.POTTED_BLUE_ORCHID).set(1, 1, 0, Blocks.POTTED_ALLIUM).set(-1, 0, 2, Blocks.MOSS_BLOCK)
                .set(-1, 1, 2, ModBlocks.HEATHER).set(1, 0, 2, ModBlocks.HARBOR_CRATE).set(2, 0, -1, Blocks.POTTED_CHERRY_SAPLING).set(-2, 0, -1, Blocks.POTTED_FLOWERING_AZALEA_BUSH);
        Blueprint fruit = drawStall(House.KILN);
        fruit.set(-1, 1, 0, Blocks.MELON).set(0, 1, 0, ModBlocks.FEAST_PLATTER).set(1, 1, 0, Blocks.PUMPKIN).set(-1, 0, 2, Blocks.BARREL).set(1, 0, 2, Blocks.HAY_BLOCK)
                .set(1, 1, 2, Blocks.CARVED_PUMPKIN).set(3, 0, 1, ModBlocks.HARBOR_CRATE);
        Blueprint glass = drawStall(House.TIDE);
        glass.set(-1, 1, 0, ModBlocks.GLASS_FLOAT).set(1, 1, 0, ModBlocks.GLASS_FLOAT).set(0, 1, 0, Blocks.SEA_PICKLE.getDefaultState().with(SeaPickleBlock.PICKLES, 3)
                .with(SeaPickleBlock.WATERLOGGED, false)).set(-1, 0, 2, ModBlocks.HARBOR_CRATE).set(-1, 1, 2, ModBlocks.GLASS_FLOAT).set(1, 0, 2, ModBlocks.ROPE_COIL);
        Blueprint candles = drawStall(House.COMET);
        candles.set(-1, 1, 0, lit(Blocks.PURPLE_CANDLE)).set(0, 1, 0, lit(Blocks.WHITE_CANDLE)).set(1, 1, 0, lit(Blocks.YELLOW_CANDLE)).set(-1, 0, 2, Blocks.HONEYCOMB_BLOCK)
                .set(1, 0, 2, ModBlocks.HARBOR_CRATE).set(1, 1, 2, lit(Blocks.LIGHT_BLUE_CANDLE));
        plan.stamp(flowers, -14, 0, -4, BlockRotation.CLOCKWISE_90).stamp(fruit, -14, 0, 4, BlockRotation.CLOCKWISE_90)
                .stamp(glass, 14, 0, -4, BlockRotation.COUNTERCLOCKWISE_90).stamp(candles, 14, 0, 4, BlockRotation.COUNTERCLOCKWISE_90);
        for (int side : new int[]{-1, 1}) {
            Mason.tree(plan, side * 18, 0, 0, 4, 3.0, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES);
            plan.set(side * 18, -1, 0, Blocks.GRASS_BLOCK);
            for (Direction around : Direction.Type.HORIZONTAL) {
                plan.set(side * 18 + around.getOffsetX(), 0, around.getOffsetZ(), stairs(ModBlocks.DECK_STAIRS, around.getOpposite()));
            }
        }
    }

    private static BlockState lit(Block candle) {
        return candle.getDefaultState().with(CandleBlock.CANDLES, 4).with(CandleBlock.LIT, true);
    }

    /** Four posts, a counter and a striped roof. The front looks north. */
    private static Blueprint drawStall(House house) {
        Blueprint plan = new Blueprint();
        for (int x = -2; x <= 2; x++) {
            for (int z = 0; z <= 3; z++) {
                plan.set(x, z < 2 ? 3 : 4, z, (x & 1) == 0 ? Mason.cloth(house) : Blocks.WHITE_WOOL);
            }
            plan.set(x, 3, -1, facing(ModBlocks.AWNINGS.get(house), Direction.NORTH));
            plan.set(x, 0, 0, Math.abs(x) == 2 ? Blocks.DARK_OAK_FENCE : Blocks.BARREL);
        }
        for (int x : new int[]{-2, 2}) {
            plan.fill(x, 0, 0, x, 2, 0, Blocks.DARK_OAK_FENCE).fill(x, 0, 3, x, 3, 3, Blocks.DARK_OAK_FENCE);
        }
        plan.set(0, 2, 1, Mason.hangingLamp());
        return plan;
    }

    /** Lamps on posts and on chains across the street. */
    private static void drawStreet(Blueprint plan) {
        for (int z : new int[]{-29, -19, -8, 8, 19, 29}) {
            for (int side : new int[]{-1, 1}) {
                if (Math.abs(z) != 19) {
                    Mason.lampPost(plan, side * STREET, 0, z);
                }
            }
        }
        for (int z : new int[]{-27, -21, -16, -10, 10, 16, 21, 27}) {
            for (int x = -STREET; x <= STREET; x++) {
                plan.set(x, 8, z, beam(Blocks.CHAIN, Direction.Axis.X));
                if (Math.abs(x) % 3 == 0 && Math.abs(x) < STREET) {
                    plan.set(x, 7, z, x == 0 ? ModBlocks.GLASS_FLOAT.getDefaultState() : Mason.hangingLamp());
                }
            }
        }
        for (int side : new int[]{-1, 1}) {
            plan.set(side * STREET, 0, 18, Blocks.BARREL).set(side * STREET, 1, 18, Blocks.POTTED_FERN).set(side * STREET, 0, -18, ModBlocks.HARBOR_CRATE);
            // Two pillars where the causeway begins.
            plan.set(side * 6, 0, LAND_END, ModBlocks.LIMEWASH_BRICKS).fill(side * 6, 1, LAND_END, side * 6, 3, LAND_END, ModBlocks.LIMEWASH_PILLAR)
                    .set(side * 6, 4, LAND_END, ModBlocks.BRASS_BRAZIER);
        }
    }

    /** The way home: a round arch over the water, with the veil already in it. */
    private static void drawTidegate(Blueprint plan) {
        BlockState stone = ModBlocks.TIDEGATE_STONE.getDefaultState().with(TidegateStoneBlock.LIT, true);
        BlockState veil = ModBlocks.TIDEGATE_VEIL.getDefaultState().with(TidegateVeilBlock.AXIS, Direction.Axis.X);
        int[] tops = {7, 6, 5, 3};
        for (int x = -4; x <= 4; x++) {
            int out = Math.abs(x);
            int top = out < tops.length ? tops[out] : 0;
            for (int y = 0; y < top; y++) {
                plan.set(x, y, GATE, veil);
            }
            plan.set(x, -1, GATE, stone);
            // As thick as the arch falls, so that no corner stays open.
            plan.fill(x, top, GATE, x, out == 0 ? top : tops[out - 1], GATE, stone);
            for (int j : new int[]{-1, 1}) {
                plan.set(x, 0, GATE + j, ModBlocks.LIMEWASH_BRICK_SLAB);
            }
        }
        for (int side : new int[]{-1, 1}) {
            plan.set(side * 5, 0, GATE, ModBlocks.LIMEWASH_BRICKS).fill(side * 5, 1, GATE, side * 5, 5, GATE, ModBlocks.LIMEWASH_PILLAR)
                    .set(side * 5, 6, GATE, ModBlocks.BRASS_PLATING).set(side * 5, 7, GATE, ModBlocks.BRASS_BRAZIER);
            plan.set(side * 6, 0, GATE, stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, side > 0 ? Direction.WEST : Direction.EAST));
        }
        plan.set(0, 8, GATE, ModBlocks.BRASS_PLATING).set(0, 9, GATE, ModBlocks.BRASS_LAMP);
    }

    /** Bollards with chains between them, and what lies around in every harbour. */
    private static void drawEdge(Blueprint plan) {
        for (int z = SEA_END + CORNER; z <= LAND_END - CORNER; z++) {
            for (int side : new int[]{-1, 1}) {
                int x = side * HALF_WIDTH;
                int along = Math.floorMod(z, 5);
                if (along == 0) {
                    plan.set(x, 0, z, ModBlocks.LIMEWASH_BRICK_WALL);
                } else if (Math.abs(z - (side > 0 ? 4 : 18)) > 2 && (side > 0 || Math.abs(z + 10) > 2)) {
                    plan.set(x, 0, z, beam(Blocks.CHAIN, Direction.Axis.Z));
                }
                int speck = Mason.speck(x, 3, z);
                if (Math.abs(z) > 9 && speck < 5 && plan.at(side * 18, 0, z) == null) {
                    plan.set(side * 18, 0, z, speck < 2 ? Blocks.BARREL : speck < 4 ? ModBlocks.HARBOR_CRATE : ModBlocks.ROPE_COIL);
                    if (speck == 3) {
                        plan.set(side * 18, 1, z, ModBlocks.HARBOR_CRATE);
                    }
                }
            }
        }
        for (int x = -HALF_WIDTH + CORNER; x <= HALF_WIDTH - CORNER; x++) {
            boolean post = Math.floorMod(x, 5) == 0;
            plan.set(x, 0, SEA_END, post ? ModBlocks.LIMEWASH_BRICK_WALL.getDefaultState() : beam(Blocks.CHAIN, Direction.Axis.X));
        }
        for (int side : new int[]{-1, 1}) {
            Mason.lampPost(plan, side * 12, 0, SEA_END + 2);
            Mason.lampPost(plan, side * 19, 0, -8);
            Mason.lampPost(plan, side * 19, 0, 8);
            plan.fill(side * 9, 0, SEA_END + 3, side * 11, 0, SEA_END + 3, ModBlocks.HALL_BENCH);
        }
    }

    /** A little sailing boat, bow to the north. */
    private static void drawBoat(Blueprint plan, int middle, int z, House house) {
        for (int j = -5; j <= 5; j++) {
            double wide = 2.3 * Math.sqrt(Math.max(0.0, 1.0 - Math.pow(j / 5.4, 2.0)));
            for (int i = -2; i <= 2; i++) {
                if (Math.abs(i) > wide) {
                    continue;
                }
                boolean side = Math.abs(i) + 1 > wide || Math.abs(j) == 5;
                plan.set(middle + i, WATER, z + j, ModBlocks.DECK_PLANKS);
                if (side) {
                    plan.set(middle + i, WATER + 1, z + j, j == -5 || j == 5 ? ModBlocks.DECK_PLANKS : ModBlocks.DECK_SLAB);
                }
            }
        }
        plan.fill(middle, WATER + 1, z - 1, middle, WATER + 8, z - 1, Blocks.STRIPPED_SPRUCE_LOG).set(middle, WATER + 9, z - 1, ModBlocks.BRASS_LAMP);
        for (int up = 0; up < 6; up++) {
            for (int j = 0; j <= 4 - up * 2 / 3; j++) {
                plan.set(middle, WATER + 3 + up, z + j, up % 2 == 0 ? Mason.cloth(house) : Blocks.WHITE_WOOL);
            }
        }
        plan.set(middle, WATER + 1, z + 3, ModBlocks.ROPE_COIL).set(middle, WATER + 1, z - 3, ModBlocks.HARBOR_CRATE);
    }
}
