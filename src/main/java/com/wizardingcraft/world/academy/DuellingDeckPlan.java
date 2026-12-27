package com.wizardingcraft.world.academy;

import com.wizardingcraft.block.RunBlock;
import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Mason;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.Direction;

import static com.wizardingcraft.world.academy.AcademyPlan.FLOOR;
import static com.wizardingcraft.world.academy.AcademyPlan.TOWER;
import static com.wizardingcraft.world.build.Mason.beam;
import static com.wizardingcraft.world.build.Mason.facing;
import static com.wizardingcraft.world.build.Mason.stairs;

/** An old ship that was lifted out of the sea and put on trestles beside the hall. Duels are fought on its deck. */
final class DuellingDeckPlan {
    /** The layer in which people walk on deck, level with the lower gallery of the lighthouse. */
    static final int DECK = LighthousePlan.LOWER_GALLERY;
    static final int MIDDLE = 24;
    private static final int BOW = 3;
    private static final int STERN = 41;
    private static final double HALF = 5.6;
    private static final int BOW_LENGTH = 13;
    private static final int DEPTH = 4;
    private static final int STRIP_FRONT = 11;
    private static final int STRIP_BACK = 27;
    private static final int MAST = 32;
    private static final int MAST_HEIGHT = 20;
    private static final int SAIL_FOOT = 6;
    private static final int SAIL_TOP = 16;
    private static final int SAIL_HALF = 7;

    private DuellingDeckPlan() {
    }

    static void draw(Blueprint plan) {
        for (int z = BOW - 1; z <= STERN; z++) {
            drawFrame(plan, z);
        }
        drawTrestles(plan);
        drawBowsprit(plan);
        drawStrip(plan);
        drawMast(plan);
        drawWalkway(plan);
        furnish(plan);
    }

    /** How far the hull reaches to each side, at the deck and further down. */
    private static double half(double z, int down) {
        double fromBow = Math.min(1.0, (z - BOW + 0.6 - down * 0.9) / BOW_LENGTH);
        double fromStern = Math.min(1.0, (STERN - z + 6.0 - down * 0.5) / 9.0);
        if (fromBow <= 0.0 || fromStern <= 0.0) {
            return -1.0;
        }
        double round = Math.sqrt(1.0 - (1.0 - fromBow) * (1.0 - fromBow)) * (0.55 + 0.45 * fromStern);
        double belly = Math.sqrt(Math.max(0.0, 1.0 - Math.pow((down - 0.4) / (DEPTH + 1.4), 2.0)));
        return HALF * round * belly;
    }

    private static void drawFrame(Blueprint plan, int z) {
        for (int x = -6; x <= 6; x++) {
            int out = Math.abs(x);
            for (int down = 0; down <= DEPTH; down++) {
                double half = half(z, down);
                if (out > half) {
                    continue;
                }
                int y = DECK - 1 - down;
                boolean shell = out > half - 1.4 || down == DEPTH || out > half(z, down + 1) || z == STERN || out > half(z - 1, down) || down == 0;
                if (!shell) {
                    continue;
                }
                Block plank = down == 0 ? ModBlocks.DECK_PLANKS : down == 1 ? ModBlocks.LIMEWASH : down == 2 ? ModBlocks.VERDIGRIS_TILES : ModBlocks.DECK_PLANKS;
                plan.set(MIDDLE + x, y, z, plank);
            }
            // The bulwark, which is open at the stern.
            double deck = half(z, 0);
            boolean rim = out <= deck && (out > deck - 1.0 || out > half(z - 1, 0) || z == STERN);
            if (rim && !(z == STERN && out <= 1)) {
                plan.set(MIDDLE + x, DECK, z, ModBlocks.DECK_PLANKS);
                if (Math.floorMod(z - BOW, 6) == 0 && out > 1) {
                    plan.set(MIDDLE + x, DECK + 1, z, ModBlocks.BRASS_LAMP);
                }
            }
        }
    }

    private static void drawTrestles(Blueprint plan) {
        for (int z = BOW + 7; z < STERN; z += 9) {
            for (int side : new int[]{-1, 1}) {
                for (int up = 0; up < DECK - FLOOR - 1; up++) {
                    int x = MIDDLE + side * (6 - up / 2);
                    if (plan.at(x, FLOOR + up, z) == null || plan.at(x, FLOOR + up, z).isAir()) {
                        plan.set(x, FLOOR + up, z, Blocks.STRIPPED_SPRUCE_LOG);
                    }
                }
            }
            for (int x = -5; x <= 5; x++) {
                if (half(z, DEPTH) < Math.abs(x)) {
                    plan.set(MIDDLE + x, FLOOR + 1, z, beam(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
                }
            }
        }
    }

    private static void drawBowsprit(Blueprint plan) {
        for (int i = 0; i < 7; i++) {
            plan.set(MIDDLE, DECK + i / 2, BOW - i, beam(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z));
        }
        plan.set(MIDDLE, DECK + 2, BOW - 6, Mason.hangingLamp());
        plan.fill(MIDDLE, DECK - 3, BOW - 1, MIDDLE, DECK - 1, BOW - 1, ModBlocks.BRASS_PLATING);
    }

    /** The raised strip on which duels are fought. */
    private static void drawStrip(Blueprint plan) {
        for (int z = STRIP_FRONT; z <= STRIP_BACK; z++) {
            boolean end = z == STRIP_FRONT || z == STRIP_BACK;
            for (int x = -1; x <= 1; x++) {
                boolean line = Math.floorMod(z - (STRIP_FRONT + STRIP_BACK) / 2, 4) == 0;
                plan.set(MIDDLE + x, DECK, z, end ? stairs(ModBlocks.HARBOR_TILE_STAIRS, z == STRIP_FRONT ? Direction.SOUTH : Direction.NORTH)
                        : (line ? ModBlocks.BRASS_PLATING : ModBlocks.HARBOR_TILES).getDefaultState());
            }
        }
        plan.resident(MIDDLE, DECK + 1, STRIP_FRONT + 2, 0.0F, ModEntities.OLD_FIGUREHEAD::create);
    }

    private static void drawMast(Blueprint plan) {
        plan.fill(MIDDLE, DECK, MAST, MIDDLE, DECK + MAST_HEIGHT, MAST, Blocks.STRIPPED_SPRUCE_LOG);
        for (int up : new int[]{SAIL_FOOT, SAIL_TOP}) {
            for (int x = -SAIL_HALF - 1; x <= SAIL_HALF + 1; x++) {
                plan.set(MIDDLE + x, DECK + up, MAST - 1, beam(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
            }
        }
        for (int up = SAIL_FOOT + 1; up < SAIL_TOP; up++) {
            for (int x = -SAIL_HALF; x <= SAIL_HALF; x++) {
                // The wind blows into it from behind.
                double bulge = 3.2 * Math.sin(Math.PI * (up - SAIL_FOOT) / (SAIL_TOP - SAIL_FOOT)) * Math.sqrt(1.0 - Math.pow(x / (SAIL_HALF + 1.0), 2.0));
                plan.set(MIDDLE + x, DECK + up, MAST - 1 - (int) Math.round(bulge), Math.floorMod(x + 1, 6) < 3 ? Blocks.CYAN_WOOL : Blocks.WHITE_WOOL);
            }
        }
        // The crow's nest and a pennant for each House.
        Mason.disc(1.5, (x, z, distance) -> {
            if (distance > 0.0) {
                plan.set(MIDDLE + x, DECK + MAST_HEIGHT - 2, MAST + z, ModBlocks.DECK_PLANKS).set(MIDDLE + x, DECK + MAST_HEIGHT - 1, MAST + z, ModBlocks.BRASS_RAILING);
            }
        });
        for (House house : House.values()) {
            plan.set(MIDDLE, DECK + MAST_HEIGHT + 1, MAST + 1 + house.ordinal(), Mason.cloth(house));
            if (house.ordinal() < 2) {
                plan.set(MIDDLE, DECK + MAST_HEIGHT + 2, MAST + 1 + house.ordinal(), Mason.cloth(house));
            }
        }
        plan.fill(MIDDLE, DECK + MAST_HEIGHT + 1, MAST, MIDDLE, DECK + MAST_HEIGHT + 2, MAST, Blocks.STRIPPED_SPRUCE_LOG)
                .set(MIDDLE, DECK + MAST_HEIGHT + 3, MAST, ModBlocks.BRASS_LAMP);
    }

    /** From the lighthouse to the stern, with stairs down to the terrace. */
    private static void drawWalkway(Blueprint plan) {
        for (int x = 14; x <= MIDDLE + 2; x++) {
            for (int z = TOWER - 2; z <= TOWER + 2; z++) {
                if (Math.hypot(x, z - TOWER) > 14.4) {
                    boolean railed = z == TOWER + 2 || x == MIDDLE + 2 || z == TOWER - 2 && x < MIDDLE - 2 && (x < 17 || x > 19);
                    drawPlank(plan, x, z, railed);
                }
            }
        }
        for (int z = STERN + 1; z < TOWER - 2; z++) {
            for (int x = -2; x <= 2; x++) {
                drawPlank(plan, MIDDLE + x, z, Math.abs(x) == 2);
            }
        }
        for (int step = 0; step < DECK - FLOOR; step++) {
            for (int x = 17; x <= 19; x++) {
                int z = TOWER - 3 - (DECK - FLOOR - 1 - step);
                plan.set(x, FLOOR + step, z, stairs(ModBlocks.DECK_STAIRS, Direction.SOUTH));
                if (step > 0) {
                    plan.set(x, FLOOR + step - 1, z, ModBlocks.DECK_PLANKS);
                }
            }
        }
    }

    private static void drawPlank(Blueprint plan, int x, int z, boolean railed) {
        plan.set(x, DECK - 1, z, ModBlocks.DECK_PLANKS);
        if (railed) {
            boolean post = Math.floorMod(x + z, 6) == 0;
            plan.set(x, DECK, z, post ? ModBlocks.BRASS_LAMP : ModBlocks.BRASS_RAILING);
            if (post) {
                plan.fill(x, FLOOR, z, x, DECK - 2, z, Blocks.STRIPPED_SPRUCE_LOG);
            }
        }
    }

    private static void furnish(Blueprint plan) {
        BlockState bench = ModBlocks.HALL_BENCH.getDefaultState().with(RunBlock.AXIS, Direction.Axis.Z);
        for (int side : new int[]{-1, 1}) {
            plan.fill(MIDDLE + side * 4, DECK, STRIP_FRONT + 4, MIDDLE + side * 4, DECK, STRIP_FRONT + 7, bench)
                    .fill(MIDDLE + side * 4, DECK, STRIP_BACK - 6, MIDDLE + side * 4, DECK, STRIP_BACK - 3, bench);
            plan.set(MIDDLE + side * 4, DECK, STERN - 3, ModBlocks.HARBOR_CRATE).set(MIDDLE + side * 3, DECK, STERN - 2, ModBlocks.ROPE_COIL)
                    .set(MIDDLE + side * 3, DECK, MAST, ModBlocks.BRASS_BRAZIER);
        }
        plan.fill(MIDDLE + 3, DECK, STERN - 6, MIDDLE + 3, DECK + 2, STERN - 6, Blocks.STRIPPED_SPRUCE_LOG)
                .set(MIDDLE + 2, DECK + 2, STERN - 6, beam(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X)).set(MIDDLE + 2, DECK + 1, STERN - 6, ModBlocks.SHIP_BELL);
        plan.set(MIDDLE, DECK + 1, BOW + 1, facing(ModBlocks.SHIP_BELL, Direction.NORTH)).set(MIDDLE, DECK + 2, BOW + 1, ModBlocks.DECK_PLANKS)
                .set(MIDDLE - 1, DECK + 1, BOW + 1, ModBlocks.DECK_PLANKS).set(MIDDLE + 1, DECK + 1, BOW + 1, ModBlocks.DECK_PLANKS)
                .set(MIDDLE - 1, DECK + 2, BOW + 1, ModBlocks.DECK_PLANKS).set(MIDDLE + 1, DECK + 2, BOW + 1, ModBlocks.DECK_PLANKS);
    }
}
