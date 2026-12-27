package com.wizardingcraft.world.academy;

import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Mason;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.util.math.Direction;

import static com.wizardingcraft.world.academy.AcademyPlan.FLOOR;
import static com.wizardingcraft.world.build.Mason.facing;
import static com.wizardingcraft.world.build.Mason.stairs;

/** The arched stone way over the surf with its bowls of fire, two gatehouses, and the court before the hall. */
final class CausewayPlan {
    static final int FAR_END = -77;
    private static final int NEAR_END = -26;
    /** From one pier to the next. */
    private static final int SPAN = 12;
    private static final int FIRST_PIER = -34;
    private static final int COURT = 21;
    private static final int FOUNTAIN = -14;
    private static final double BASIN = 4.4;

    private CausewayPlan() {
    }

    static void draw(Blueprint plan) {
        for (int z = FAR_END; z <= NEAR_END; z++) {
            drawArch(plan, z);
            drawRoad(plan, z);
        }
        drawSteps(plan);
        drawCourt(plan);
        drawFountain(plan);
        drawGatehouse(plan, FAR_END, 9);
        drawGatehouse(plan, NEAR_END, 13);
    }

    private static void drawArch(Blueprint plan, int z) {
        int along = Math.floorMod(z - FIRST_PIER, SPAN);
        boolean pier = along < 2;
        double fromTop = (along - 6.5) / 5.3;
        int open = pier ? 0 : (int) (0.7 + 4.0 * Math.sqrt(Math.max(0.0, 1.0 - fromTop * fromTop)));
        int side = pier ? 5 : 4;
        for (int x = -side; x <= side; x++) {
            for (int y = open; y < FLOOR - 1; y++) {
                Block block = Math.abs(x) < side || y < 2 ? Mason.weathered(x, y, z) : y == open ? ModBlocks.LIMEWASH_BRICKS : Mason.weathered(x, y, z);
                plan.set(x, y, z, block);
            }
            if (pier) {
                plan.footing(x, -1, z, ModBlocks.SALTWORN_BRICKS.getDefaultState());
            }
        }
        for (int edge : new int[]{-1, 1}) {
            plan.set(edge * 5, FLOOR - 1, z, stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, edge > 0 ? Direction.WEST : Direction.EAST, BlockHalf.TOP));
        }
    }

    private static void drawRoad(Blueprint plan, int z) {
        int along = Math.floorMod(z - FIRST_PIER, SPAN);
        for (int x = -4; x <= 4; x++) {
            int out = Math.abs(x);
            Block paving = out == 4 ? ModBlocks.LIMEWASH_BRICKS : out == 3 || along == 0 ? ModBlocks.SALTWORN_BRICKS : ModBlocks.HARBOR_TILES;
            plan.set(x, FLOOR - 1, z, paving);
        }
        for (int x : new int[]{-4, 4}) {
            if (along == 0) {
                plan.set(x, FLOOR, z, ModBlocks.LIMEWASH_BRICKS).fill(x, FLOOR + 1, z, x, FLOOR + 2, z, ModBlocks.LIMEWASH_PILLAR)
                        .set(x, FLOOR + 3, z, ModBlocks.BRASS_BRAZIER);
            } else if (along == SPAN / 2) {
                plan.set(x, FLOOR, z, ModBlocks.LIMEWASH_BRICKS).set(x, FLOOR + 1, z, ModBlocks.BRASS_LAMP);
            } else {
                plan.set(x, FLOOR, z, ModBlocks.LIMEWASH_BRICK_WALL);
            }
        }
    }

    /** Down from the far end to wherever the land is. */
    private static void drawSteps(Blueprint plan) {
        for (int i = 0; i < FLOOR; i++) {
            int z = FAR_END - 3 - i;
            for (int x = -3; x <= 3; x++) {
                int top = FLOOR - 1 - i;
                plan.set(x, top, z, Math.abs(x) == 3 ? ModBlocks.LIMEWASH_BRICKS.getDefaultState() : stairs(ModBlocks.SALTWORN_BRICK_STAIRS, Direction.SOUTH));
                for (int y = 0; y < top; y++) {
                    plan.set(x, y, z, Mason.weathered(x, y, z));
                }
                plan.footing(x, -1, z, ModBlocks.SALTWORN_BRICKS.getDefaultState());
            }
        }
    }

    /** Two round towers with pointed copper roofs and a gallery over the road between them. */
    private static void drawGatehouse(Blueprint plan, int z, int height) {
        for (int side : new int[]{-1, 1}) {
            Mason.disc(3.4, (i, j, distance) -> {
                for (int y = 0; y < FLOOR; y++) {
                    plan.set(side * 7 + i, y, z + j, Mason.weathered(i, y, j));
                }
                plan.footing(side * 7 + i, -1, z + j, ModBlocks.SALTWORN_BRICKS.getDefaultState());
            });
            Mason.turret(plan, side * 7, FLOOR, z, height, 3.0);
            plan.set(side * 7, FLOOR + 6, z - 4, facing(ModBlocks.BANNERS.get(side < 0 ? House.KILN : House.TIDE), Direction.NORTH));
            plan.set(side * 7, FLOOR + 6, z + 4, facing(ModBlocks.BANNERS.get(side < 0 ? House.BRIAR : House.COMET), Direction.SOUTH));
        }
        for (int x = -4; x <= 4; x++) {
            // An opening five wide and six high, with round corners.
            boolean open = Math.abs(x) <= 2;
            for (int j = -1; j <= 1; j++) {
                plan.fill(x, FLOOR + 6, z + j, x, FLOOR + 7, z + j, ModBlocks.LIMEWASH);
                plan.set(x, FLOOR - 1, z + j, open ? ModBlocks.HARBOR_TILES : ModBlocks.SALTWORN_BRICKS);
                if (!open) {
                    plan.fill(x, FLOOR, z + j, x, FLOOR + 5, z + j, ModBlocks.LIMEWASH_BRICKS);
                } else if (Math.abs(x) == 2) {
                    plan.set(x, FLOOR + 5, z + j, stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, x > 0 ? Direction.EAST : Direction.WEST, BlockHalf.TOP));
                }
            }
            plan.set(x, FLOOR + 8, z, ModBlocks.VERDIGRIS_TILES);
            plan.set(x, FLOOR + 8, z - 1, stairs(ModBlocks.VERDIGRIS_TILE_STAIRS, Direction.SOUTH));
            plan.set(x, FLOOR + 8, z + 1, stairs(ModBlocks.VERDIGRIS_TILE_STAIRS, Direction.NORTH));
            plan.set(x, FLOOR + 9, z, ModBlocks.VERDIGRIS_TILE_SLAB);
        }
        int x = -3;
        for (House house : House.values()) {
            plan.set(x, FLOOR + 7, z - 2, facing(ModBlocks.SHIELDS.get(house), Direction.NORTH));
            plan.set(-x, FLOOR + 7, z + 2, facing(ModBlocks.SHIELDS.get(house), Direction.SOUTH));
            x += 2;
        }
        plan.set(0, FLOOR + 5, z, Mason.hangingLamp());
    }

    private static void drawCourt(Blueprint plan) {
        for (int x = -COURT; x <= COURT; x++) {
            for (int z = NEAR_END + 1; z < -3; z++) {
                double toFountain = Math.hypot(x, z - FOUNTAIN);
                boolean border = Math.abs(x) == 3 && toFountain > 7.5 || toFountain > 6.6 && toFountain <= 7.5 && Math.abs(x) > 2
                        || Math.abs(z - FOUNTAIN) == 2 && toFountain > 7.5;
                boolean path = Math.abs(x) < 3 || toFountain <= 6.6 || Math.abs(z - FOUNTAIN) < 2;
                plan.set(x, FLOOR - 1, z, border ? ModBlocks.SALTWORN_BRICKS : path ? ModBlocks.HARBOR_TILES : Blocks.GRASS_BLOCK);
                if (!border && !path) {
                    RockPlan.plant(plan, x, FLOOR, z);
                }
                boolean wall = Math.abs(x) == COURT || z == NEAR_END + 1 && Math.abs(x) > 9;
                if (wall && Math.abs(z - FOUNTAIN) > 2) {
                    boolean post = Math.floorMod(Math.abs(x) == COURT ? z - FOUNTAIN - 3 : x - 3, 6) == 0;
                    plan.set(x, FLOOR - 1, z, ModBlocks.SALTWORN_BRICKS).set(x, FLOOR, z, ModBlocks.LIMEWASH_BRICKS)
                            .set(x, FLOOR + 1, z, post ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.LIMEWASH_BRICK_WALL);
                    if (post) {
                        plan.set(x, FLOOR + 2, z, ModBlocks.BRASS_LAMP);
                    }
                }
            }
        }
        for (int side : new int[]{-1, 1}) {
            for (int z : new int[]{FOUNTAIN - 7, FOUNTAIN + 7}) {
                Mason.tree(plan, side * 14, FLOOR, z, 5, 3.6, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES);
                Mason.lampPost(plan, side * 5, FLOOR, z);
            }
            plan.fill(side * 9, FLOOR, FOUNTAIN - 4, side * 11, FLOOR, FOUNTAIN - 4, ModBlocks.HALL_BENCH);
            plan.fill(side * 9, FLOOR, FOUNTAIN + 4, side * 11, FLOOR, FOUNTAIN + 4, ModBlocks.HALL_BENCH);
        }
    }

    private static void drawFountain(Blueprint plan) {
        Mason.disc(BASIN, (x, j, distance) -> {
            int z = FOUNTAIN + j;
            boolean rim = Mason.isRim(x, j, BASIN);
            plan.set(x, FLOOR - 1, z, rim ? ModBlocks.LIMEWASH_BRICKS : distance < 2.2 ? Blocks.SEA_LANTERN : Blocks.PRISMARINE);
            plan.set(x, FLOOR, z, rim ? ModBlocks.LIMEWASH_BRICKS : Blocks.WATER);
        });
        plan.set(0, FLOOR, FOUNTAIN, ModBlocks.LIMEWASH_BRICKS).fill(0, FLOOR + 1, FOUNTAIN, 0, FLOOR + 2, FOUNTAIN, ModBlocks.LIMEWASH_PILLAR)
                .set(0, FLOOR + 3, FOUNTAIN, ModBlocks.BRASS_PLATING).set(0, FLOOR + 5, FOUNTAIN, ModBlocks.GLASS_FLOAT);
        for (Direction side : Direction.Type.HORIZONTAL) {
            plan.set(side.getOffsetX(), FLOOR + 3, FOUNTAIN + side.getOffsetZ(),
                    stairs(ModBlocks.VERDIGRIS_TILE_STAIRS, side.getOpposite(), BlockHalf.TOP));
        }
    }
}
