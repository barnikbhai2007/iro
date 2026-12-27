package com.wizardingcraft.world.academy;

import com.wizardingcraft.block.RunBlock;
import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Mason;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import static com.wizardingcraft.world.academy.AcademyPlan.FLOOR;
import static com.wizardingcraft.world.build.Mason.facing;
import static com.wizardingcraft.world.build.Mason.stairs;

/**
 * The Lamp Hall: 42 blocks long, 23 wide and 20 high inside. Four long tables stand under 24 floats and a vault of
 * tideglass between wooden ribs, like the inside of a ship that lies upside down.
 */
public final class LampHallPlan {
    private static final int LENGTH = 42;
    /** From the middle of the aisle to the walls. */
    private static final int HALF = 11;
    private static final int BAY = 6;
    private static final int EAVES = 15;
    private static final double ROOF_HALF = 15.7;
    private static final double ROOF_HEIGHT = 10.0;
    private static final int PORTHOLE = 17;
    private static final int DAIS = 36;
    /** Beside the doors. */
    public static final BlockPos WELL = new BlockPos(-8, FLOOR, 1);

    private LampHallPlan() {
    }

    static void draw(Blueprint plan) {
        drawFloor(plan);
        drawSides(plan);
        drawVault(plan);
        Mason.roof(plan, -16, -3, 16, LENGTH + 1, FLOOR + EAVES, (x, z) -> Mason.dome(Math.abs(x), ROOF_HALF, ROOF_HEIGHT),
                (x, z) -> z < -2 ? Mason.WHITE : Math.floorMod(z, BAY) == 0 ? Mason.BRASS : Mason.TILES);
        drawFront(plan);
        drawBack(plan);
        drawTables(plan);
        drawDais(plan);
        drawFloats(plan);
        plan.set(WELL.getX(), WELL.getY(), WELL.getZ(), ModBlocks.TIDEWELL);
    }

    private static int gable(int x) {
        return EAVES + (int) Math.round(Mason.dome(Math.abs(x), ROOF_HALF, ROOF_HEIGHT));
    }

    /** The layer of the vault over a column, counted from the floor. */
    private static int vault(int x) {
        return (int) Math.round(11.0 + Mason.dome(Math.abs(x), 12.6, 9.0));
    }

    private static void drawFloor(Blueprint plan) {
        for (int x = -HALF - 2; x <= HALF + 2; x++) {
            for (int z = -2; z <= LENGTH; z++) {
                Block tile = z % BAY == 0 || Math.abs(x) == HALF ? ModBlocks.LIMEWASH : ModBlocks.HARBOR_TILES;
                plan.set(x, FLOOR - 1, z, tile);
                if (z >= 0 && z < DAIS - 2 && Math.abs(x) <= 2) {
                    plan.set(x, FLOOR, z, Math.abs(x) == 2 ? Blocks.WHITE_CARPET : Blocks.CYAN_CARPET);
                }
            }
        }
    }

    private static void drawSides(Blueprint plan) {
        for (int side : new int[]{-1, 1}) {
            int inner = side * (HALF + 1);
            int outer = side * (HALF + 2);
            Direction inwards = side > 0 ? Direction.WEST : Direction.EAST;
            for (int z = 0; z < LENGTH; z++) {
                int place = z % BAY;
                boolean pier = place == 0;
                boolean window = place >= 2 && place <= 4;
                for (int up = 0; up <= EAVES; up++) {
                    int y = FLOOR + up;
                    if (window && up >= 4 && up <= 12) {
                        if (up == 12 && place != 3) {
                            BlockState corner = stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, place == 2 ? Direction.NORTH : Direction.SOUTH, BlockHalf.TOP);
                            plan.set(inner, y, z, corner).set(outer, y, z, corner);
                        } else {
                            plan.set(outer, y, z, ModBlocks.LEADED_SEAGLASS_PANE);
                        }
                        continue;
                    }
                    plan.set(inner, y, z, pier ? ModBlocks.LIMEWASH_PILLAR : up < 3 ? ModBlocks.DECK_PLANKS : ModBlocks.LIMEWASH);
                    plan.set(outer, y, z, up < 2 ? Mason.weathered(outer, up, z) : up == 3 || up == 13 ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.LIMEWASH);
                }
                plan.set(side * (HALF + 3), FLOOR + EAVES, z, ModBlocks.LIMEWASH_BRICKS);
                if (pier) {
                    drawButtress(plan, side, z, inwards);
                }
            }
            for (int bay = 1; bay < LENGTH / BAY; bay++) {
                House house = House.values()[(side > 0 ? 2 : 0) + bay % 2];
                plan.set(side * HALF, FLOOR + 11, bay * BAY, facing(ModBlocks.BANNERS.get(house), inwards));
            }
        }
    }

    private static void drawButtress(Blueprint plan, int side, int z, Direction inwards) {
        int near = side * (HALF + 3);
        int far = side * (HALF + 4);
        for (int up = 0; up < 10; up++) {
            plan.set(near, FLOOR + up, z, up < 2 ? Mason.weathered(near, up, z) : ModBlocks.LIMEWASH_BRICKS);
            if (up < 6) {
                plan.set(far, FLOOR + up, z, up < 2 ? Mason.weathered(far, up, z) : ModBlocks.LIMEWASH_BRICKS);
            }
        }
        plan.set(near, FLOOR + 10, z, stairs(ModBlocks.VERDIGRIS_TILE_STAIRS, inwards)).set(far, FLOOR + 6, z, stairs(ModBlocks.VERDIGRIS_TILE_STAIRS, inwards));
        plan.set(near, FLOOR + EAVES - 1, z, Mason.hangingLamp());
    }

    private static void drawVault(Blueprint plan) {
        for (int x = -HALF; x <= HALF; x++) {
            int top = vault(x);
            int foot = Math.min(top, vault(Math.abs(x) + 1) + 1);
            for (int z = 0; z < LENGTH; z++) {
                boolean rib = z % BAY == 0 || z == LENGTH - 1;
                if (rib) {
                    plan.fill(x, FLOOR + foot - 1, z, x, FLOOR + top, z, ModBlocks.DECK_PLANKS);
                } else {
                    plan.fill(x, FLOOR + foot, z, x, FLOOR + top, z, x == 0 ? ModBlocks.DECK_PLANKS : ModBlocks.TIDEGLASS);
                }
            }
        }
    }

    private static void drawFront(Blueprint plan) {
        for (int x = -HALF - 2; x <= HALF + 2; x++) {
            int out = Math.abs(x);
            for (int up = 0; up < gable(x); up++) {
                int y = FLOOR + up;
                double toPorthole = Math.hypot(x, up - PORTHOLE);
                boolean door = out <= 2 && up <= 5 || out <= 1 && up == 6;
                boolean window = (out == 8 || out == 9) && up >= 3 && up <= 9;
                Block wall = up < 2 ? Mason.weathered(x, up, -2) : out >= HALF + 1 && up % 4 < 2 ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.LIMEWASH;
                if (door) {
                    continue;
                }
                if (window) {
                    plan.set(x, y, -2, ModBlocks.LEADED_SEAGLASS_PANE);
                } else if (toPorthole <= 4.7) {
                    // A compass star of yellow glass in the middle of the sea.
                    int far = Math.max(out, Math.abs(up - PORTHOLE));
                    int near = Math.min(out, Math.abs(up - PORTHOLE));
                    plan.set(x, y, -2, near <= (4.8 - far) * 0.32 ? Blocks.YELLOW_STAINED_GLASS : ModBlocks.LEADED_SEAGLASS);
                } else {
                    boolean ring = toPorthole <= 5.8;
                    plan.set(x, y, -2, ring ? ModBlocks.BRASS_PLATING : wall).set(x, y, -1, ring ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.LIMEWASH);
                }
            }
        }
        for (int side : new int[]{-1, 1}) {
            BlockState corner = stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, side > 0 ? Direction.EAST : Direction.WEST, BlockHalf.TOP);
            plan.set(side * 2, FLOOR + 6, -2, corner).set(side * 2, FLOOR + 6, -1, corner);
            // The leaves of the great door, folded back against the wall.
            plan.fill(side * 3, FLOOR, 0, side * 3, FLOOR + 5, 1, ModBlocks.DECK_PLANKS).set(side * 3, FLOOR + 2, 0, ModBlocks.BRASS_PLATING)
                    .set(side * 3, FLOOR + 4, 0, ModBlocks.BRASS_PLATING);
            Mason.turret(plan, side * 15, FLOOR, -1, 21, 2.9);
            drawPorch(plan, side);
            House inner = side < 0 ? House.BRIAR : House.COMET;
            House outer = side < 0 ? House.KILN : House.TIDE;
            plan.set(side * 6, FLOOR + 10, -3, facing(ModBlocks.BANNERS.get(inner), Direction.NORTH)).set(side * 11, FLOOR + 10, -3, facing(ModBlocks.BANNERS.get(outer), Direction.NORTH));
            plan.set(side * 6, FLOOR + 12, -3, facing(ModBlocks.SHIELDS.get(inner), Direction.NORTH)).set(side * 11, FLOOR + 12, -3, facing(ModBlocks.SHIELDS.get(outer), Direction.NORTH));
            // Inside, over the door.
            plan.set(side * 5, FLOOR + 9, 0, facing(ModBlocks.BANNERS.get(inner), Direction.SOUTH)).set(side * 10, FLOOR + 9, 0, facing(ModBlocks.BANNERS.get(outer), Direction.SOUTH));
        }
        Mason.roof(plan, -5, -6, 5, -3, FLOOR + 8, (x, z) -> Mason.dome(Math.abs(x), 5.7, 3.0), (x, z) -> z == -6 ? Mason.WHITE : Mason.TILES);
        plan.set(0, FLOOR + 7, -4, Mason.hangingLamp()).set(0, FLOOR + 8, -4, ModBlocks.DECK_PLANKS);
    }

    private static void drawPorch(Blueprint plan, int side) {
        plan.fill(side * 4, FLOOR, -6, side * 4, FLOOR, -6, ModBlocks.SALTWORN_BRICKS).fill(side * 4, FLOOR + 1, -6, side * 4, FLOOR + 6, -6, ModBlocks.LIMEWASH_PILLAR);
        plan.fill(side * 4, FLOOR + 7, -6, side * 4, FLOOR + 7, -3, ModBlocks.LIMEWASH_BRICKS).fill(side * 3, FLOOR, -3, side * 4, FLOOR + 6, -3, ModBlocks.LIMEWASH_BRICKS);
        plan.set(side * 3, FLOOR + 7, -3, ModBlocks.LIMEWASH_BRICKS);
        for (int x = -4; x <= 4; x++) {
            for (int z = -6; z <= -3; z++) {
                plan.set(x, FLOOR - 1, z, Math.abs(x) == 4 ? ModBlocks.SALTWORN_BRICKS : ModBlocks.HARBOR_TILES);
            }
        }
    }

    /** The wall towards the lighthouse, with a round window that glows in the colours of all Houses. */
    private static void drawBack(Blueprint plan) {
        for (int x = -HALF - 2; x <= HALF + 2; x++) {
            for (int up = 0; up < gable(x); up++) {
                double toWindow = Math.hypot(x, up - 13);
                boolean spoke = x == 0 || up == 13;
                House pane = x < 0 ? up > 13 ? House.KILN : House.BRIAR : up > 13 ? House.COMET : House.TIDE;
                plan.set(x, FLOOR + up, LENGTH, toWindow > 5.6 ? ModBlocks.LIMEWASH : toWindow > 4.6 || spoke ? ModBlocks.BRASS_PLATING : Mason.glass(pane));
            }
        }
    }

    private static void drawTables(Blueprint plan) {
        BlockState table = ModBlocks.HALL_TABLE.getDefaultState().with(RunBlock.AXIS, Direction.Axis.Z);
        BlockState bench = ModBlocks.HALL_BENCH.getDefaultState().with(RunBlock.AXIS, Direction.Axis.Z);
        for (int side : new int[]{-1, 1}) {
            for (int row : new int[]{4, 8}) {
                for (int z = 4; z <= DAIS - 3; z++) {
                    // Halfway down, one can walk through between them.
                    if (z == 18 || z == 19) {
                        continue;
                    }
                    plan.set(side * (row - 1), FLOOR, z, bench).set(side * (row + 2), FLOOR, z, bench);
                    for (int half = 0; half < 2; half++) {
                        int x = side * (row + half);
                        Direction guest = side > 0 == (half == 0) ? Direction.WEST : Direction.EAST;
                        boolean platter = z % 5 == 2 && half == (z / 5) % 2;
                        plan.set(x, FLOOR, z, table).set(x, FLOOR + 1, z, facing(platter ? ModBlocks.FEAST_PLATTER : ModBlocks.PLACE_SETTING, guest));
                    }
                }
            }
        }
    }

    private static void drawDais(Blueprint plan) {
        int top = FLOOR + 2;
        for (int x = -6; x <= 6; x++) {
            plan.set(x, FLOOR, DAIS - 2, stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, Direction.SOUTH));
            plan.set(x, FLOOR, DAIS - 1, ModBlocks.LIMEWASH_BRICKS).set(x, FLOOR + 1, DAIS - 1, stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, Direction.SOUTH));
            for (int z = DAIS; z < LENGTH; z++) {
                boolean edge = Math.abs(x) == 6 || z == DAIS;
                plan.set(x, FLOOR, z, ModBlocks.LIMEWASH_BRICKS).set(x, FLOOR + 1, z, edge ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.DECK_PLANKS);
                if (Math.abs(x) == 6) {
                    plan.set(x, top, z, ModBlocks.BRASS_RAILING);
                }
            }
        }
        plan.set(0, top, DAIS + 1, ModBlocks.KINDLING_PEDESTAL).set(0, top + 1, DAIS + 1, facing(ModBlocks.KINDLING_LANTERN, Direction.NORTH));
        plan.set(-4, top, DAIS + 1, facing(ModBlocks.CORMORANT_LECTERN, Direction.NORTH)).set(4, top, DAIS + 1, ModBlocks.BRASS_BRAZIER);
        // The keepers' table, with a chair for each House.
        for (int x = -4; x <= 4; x++) {
            plan.set(x, top, DAIS + 3, ModBlocks.HALL_TABLE);
            plan.set(x, top + 1, DAIS + 3, facing(x == 0 ? ModBlocks.FEAST_PLATTER : ModBlocks.PLACE_SETTING, Direction.SOUTH));
        }
        int[] chairs = {-4, -2, 2, 4};
        int[] columns = {-5, -3, 3, 5};
        for (House house : House.values()) {
            plan.set(chairs[house.ordinal()], top, DAIS + 4, facing(ModBlocks.ARMCHAIRS.get(house), Direction.NORTH));
            plan.fill(columns[house.ordinal()], top, DAIS + 5, columns[house.ordinal()], top + 6, DAIS + 5, ModBlocks.TIDE_COLUMNS.get(house));
        }
    }

    private static void drawFloats(Blueprint plan) {
        for (int row = 0; row < 6; row++) {
            for (int column = 0; column < 4; column++) {
                int x = -9 + column * 6 + (row % 2 == 0 ? 0 : (column < 2 ? 1 : -1));
                int z = 4 + row * 6 + (column % 2) * 2;
                plan.set(x, FLOOR + 8 + Mason.speck(row, 3, column) % 5, z, ModBlocks.GLASS_FLOAT);
            }
        }
        for (int z = 3; z < LENGTH; z += 6) {
            for (int x : new int[]{-11, 11}) {
                plan.set(x, FLOOR + 3, z, Mason.light(12));
            }
            plan.set(0, FLOOR + 6, z, Mason.light(13)).set(0, FLOOR + 14, z, Mason.light(13));
        }
    }
}
