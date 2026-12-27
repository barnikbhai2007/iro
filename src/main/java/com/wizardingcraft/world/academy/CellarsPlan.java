package com.wizardingcraft.world.academy;

import com.wizardingcraft.block.HouseDoorBlock;
import com.wizardingcraft.house.House;
import com.wizardingcraft.loot.ModChests;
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

/** Under the hall, behind a curtain of falling water: the cellars of House Tide, with a pool and windows into the sea. */
public final class CellarsPlan {
    /** The layer in which people walk. */
    private static final int LEVEL = 1;
    private static final int CEILING = FLOOR - 1;
    private static final int HALF = 10;
    private static final int FRONT = 5;
    private static final int BACK = 37;
    private static final int BAY = 6;
    private static final int POOL = 21;
    public static final BlockPos WELL = new BlockPos(-7, LEVEL, 9);

    private CellarsPlan() {
    }

    static void draw(Blueprint plan) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = FRONT; z <= BACK; z++) {
                double toPool = Math.max(Math.abs(x) - 2.0, Math.abs(z - POOL) - 5.0);
                boolean lines = Math.floorMod(x + z, 6) == 0 || Math.floorMod(x - z, 6) == 0;
                plan.set(x, LEVEL - 1, z, lines ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE_BRICKS);
                if (toPool <= 0.0) {
                    plan.set(x, LEVEL - 2, z, (x + z) % 4 == 0 ? Blocks.SEA_LANTERN : Blocks.PRISMARINE).set(x, LEVEL - 1, z, Blocks.WATER);
                } else if (toPool <= 1.0) {
                    plan.set(x, LEVEL - 1, z, ModBlocks.LIMEWASH_BRICKS);
                }
                for (int y = LEVEL; y < CEILING; y++) {
                    plan.erase(x, y, z);
                }
            }
        }
        drawWalls(plan);
        drawArches(plan);
        drawStairs(plan);
        furnish(plan);
        plan.set(WELL.getX(), WELL.getY(), WELL.getZ(), ModBlocks.TIDEWELL);
    }

    private static void drawWalls(Blueprint plan) {
        for (int z = FRONT - 1; z <= BACK + 1; z++) {
            for (int side : new int[]{-1, 1}) {
                boolean window = Math.floorMod(z - FRONT, BAY) != 0 && z > FRONT && z < BACK;
                for (int y = LEVEL - 1; y < CEILING; y++) {
                    boolean glass = window && y >= LEVEL && y < CEILING - 1;
                    plan.set(side * (HALF + 1), y, z, glass ? ModBlocks.LEADED_SEAGLASS : Mason.weathered(side, y, z));
                    if (glass) {
                        // A strip of sea with a garden in it.
                        for (int out = 2; out <= 3; out++) {
                            plan.set(side * (HALF + out), y, z, sea(side * out, y, z)).set(side * (HALF + out), LEVEL - 1, z, Blocks.SAND);
                        }
                        plan.set(side * (HALF + 4), y, z, Mason.speck(side, y, z) < 3 ? Blocks.SEA_LANTERN : Blocks.PRISMARINE);
                    }
                }
            }
        }
        for (int x = -HALF; x <= HALF; x++) {
            for (int y = LEVEL; y < CEILING; y++) {
                plan.set(x, y, FRONT - 1, Mason.weathered(x, y, 1)).set(x, y, BACK + 1, Mason.weathered(x, y, 2));
            }
        }
    }

    private static BlockState sea(int x, int y, int z) {
        if (y != LEVEL) {
            return Blocks.WATER.getDefaultState();
        }
        Block plant = switch (Mason.speck(x, 3, z)) {
            case 0, 1, 2, 3 -> Blocks.SEAGRASS;
            case 4 -> Blocks.TUBE_CORAL;
            case 5 -> Blocks.BRAIN_CORAL;
            case 6 -> Blocks.FIRE_CORAL;
            case 7 -> Blocks.HORN_CORAL_FAN;
            case 8 -> Blocks.BUBBLE_CORAL_FAN;
            default -> Blocks.WATER;
        };
        return plant.getDefaultState();
    }

    private static void drawArches(Blueprint plan) {
        for (int z = FRONT + BAY; z < BACK; z += BAY) {
            for (int side : new int[]{-1, 1}) {
                plan.fill(side * 5, LEVEL, z, side * 5, CEILING - 1, z, ModBlocks.LIMEWASH_PILLAR);
                plan.set(side * 4, CEILING - 1, z, stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, side > 0 ? Direction.EAST : Direction.WEST, BlockHalf.TOP));
                plan.set(side * 6, CEILING - 1, z, stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, side > 0 ? Direction.WEST : Direction.EAST, BlockHalf.TOP));
                plan.set(side * HALF, CEILING - 1, z, stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, side > 0 ? Direction.EAST : Direction.WEST, BlockHalf.TOP));
                plan.set(side * 8, CEILING - 1, z, Mason.hangingLamp());
            }
            plan.set(0, CEILING - 1, z, Mason.hangingLamp());
        }
    }

    /** From the lighthouse down under the dais. */
    private static void drawStairs(Blueprint plan) {
        for (int step = 0; step <= 5; step++) {
            int z = 43 - step;
            int foot = FLOOR - 1 - Math.max(0, step - 1);
            int head = z >= 42 ? FLOOR + 2 : z == 41 ? FLOOR + 1 : Math.min(FLOOR + 1, foot + 4);
            for (int x = -2; x <= 2; x++) {
                boolean wall = Math.abs(x) == 2;
                for (int y = LEVEL - 1; y < head; y++) {
                    if (wall || y < foot) {
                        if (y < FLOOR || z == 43) {
                            plan.set(x, y, z, Mason.weathered(x, y, z));
                        }
                    } else if (y == foot) {
                        plan.set(x, y, z, step == 0 ? ModBlocks.SALTWORN_BRICKS.getDefaultState() : stairs(ModBlocks.SALTWORN_BRICK_STAIRS, Direction.SOUTH));
                    } else {
                        plan.erase(x, y, z);
                    }
                }
            }
        }
        for (int x = -1; x <= 1; x++) {
            for (int y = LEVEL; y < CEILING; y++) {
                plan.erase(x, y, BACK + 1);
            }
            plan.set(x, LEVEL, BACK + 1, stairs(ModBlocks.SALTWORN_BRICK_STAIRS, Direction.SOUTH));
            plan.set(x, FLOOR + 3, 43, ModBlocks.LIMEWASH_BRICKS);
        }
        plan.set(-2, FLOOR - 1, 41, Blocks.SEA_LANTERN).set(2, FLOOR - 1, 41, Blocks.SEA_LANTERN);
        // The frame of the door in the lighthouse.
        for (int up = 0; up < 4; up++) {
            for (int x : new int[]{-2, 2}) {
                plan.set(x, FLOOR + up, 44, up == 3 ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.LIMEWASH_PILLAR);
            }
        }
        for (int x = -1; x <= 1; x++) {
            plan.set(x, FLOOR - 1, 44, ModBlocks.HARBOR_TILES).set(x, FLOOR + 3, 44, ModBlocks.LIMEWASH_BRICKS);
        }
        HouseDoorBlock.draw(plan, ModBlocks.HOUSE_DOORS.get(House.TIDE), 0, FLOOR, 44, Direction.SOUTH);
    }

    private static void furnish(Blueprint plan) {
        for (int side : new int[]{-1, 1}) {
            Direction pool = side > 0 ? Direction.WEST : Direction.EAST;
            for (int z = POOL - 4; z <= POOL + 4; z += 4) {
                plan.set(side * 4, LEVEL, z, facing(ModBlocks.ARMCHAIRS.get(House.TIDE), pool));
            }
            for (int z = FRONT + 1; z <= FRONT + 4; z += 3) {
                Mason.bed(plan, House.TIDE, side * 8, LEVEL, z, pool.getOpposite());
                plan.chest(side * 9, LEVEL, z + 1, side > 0 ? Direction.WEST : Direction.EAST, ModChests.ACADEMY);
            }
            for (int z = BACK - 4; z <= BACK - 1; z += 3) {
                Mason.bed(plan, House.TIDE, side * 8, LEVEL, z, pool.getOpposite());
            }
            for (int x = 6; x <= 7; x++) {
                for (int z = POOL - 5; z <= POOL + 5; z++) {
                    plan.set(side * x, LEVEL, z, x == 6 ? Blocks.LIGHT_BLUE_CARPET : Blocks.WHITE_CARPET);
                }
            }
            plan.set(side * 3, LEVEL + 2, FRONT, facing(ModBlocks.BANNERS.get(House.TIDE), Direction.SOUTH));
            plan.set(side * 6, LEVEL, FRONT, Blocks.BOOKSHELF).set(side * 5, LEVEL, FRONT, Blocks.BOOKSHELF).set(side * 6, LEVEL + 1, FRONT, ModBlocks.BRASS_LAMP);
        }
        plan.set(0, LEVEL + 2, FRONT, facing(ModBlocks.SHIELDS.get(House.TIDE), Direction.SOUTH)).set(0, LEVEL, FRONT + 1, ModBlocks.BRASS_BRAZIER);
        for (int row = 0; row < 3; row++) {
            plan.set(0, LEVEL + 1, POOL - 4 + row * 4, ModBlocks.GLASS_FLOAT);
        }
    }
}
