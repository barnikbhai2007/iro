package com.wizardingcraft.world.academy;

import com.wizardingcraft.block.HouseDoorBlock;
import com.wizardingcraft.house.House;
import com.wizardingcraft.loot.ModChests;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Mason;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import static com.wizardingcraft.world.academy.AcademyPlan.FLOOR;
import static com.wizardingcraft.world.academy.AcademyPlan.TOWER;
import static com.wizardingcraft.world.build.Mason.facing;
import static com.wizardingcraft.world.build.Mason.stairs;

/** A slim tower at the end of a high bridge. Under its dome, beside a telescope as long as a boat, lives House Comet. */
public final class ObservatoryPlan {
    private static final int X = 32;
    private static final int ROOM = LighthousePlan.UPPER_GALLERY;
    private static final double SHAFT = 5.6;
    private static final double INSIDE = 7.5;
    private static final double OUTSIDE = 8.7;
    private static final int WALLS = 4;
    private static final double DOME = 9.6;
    private static final double DOME_HEIGHT = 8.6;
    public static final BlockPos WELL = new BlockPos(X - 5, ROOM, TOWER + 4);

    private ObservatoryPlan() {
    }

    static void draw(Blueprint plan) {
        drawShaft(plan);
        drawBridge(plan);
        drawRoom(plan);
        drawDome(plan);
        drawTelescope(plan);
        furnish(plan);
        plan.set(WELL.getX(), WELL.getY(), WELL.getZ(), ModBlocks.TIDEWELL);
    }

    private static void drawShaft(Blueprint plan) {
        int height = ROOM - FLOOR - 1;
        for (int up = 0; up < height; up++) {
            // The tower flares out under the room.
            double radius = up < 2 ? SHAFT + 0.9 : SHAFT + Math.max(0.0, up - (height - 4)) * 0.9;
            int layer = up;
            Mason.disc(radius, (x, z, distance) -> {
                if (distance > radius - 2.0 || layer == 0) {
                    boolean band = layer % 6 == 5;
                    boolean light = Math.min(Math.abs(x), Math.abs(z)) == 0 && layer % 6 >= 2 && layer % 6 <= 3 && layer < height - 5;
                    plan.set(X + x, FLOOR + layer, TOWER + z, layer < 2 ? Mason.weathered(x, layer, z)
                            : light && distance > radius - 1.0 ? ModBlocks.LEADED_SEAGLASS : band ? ModBlocks.VERDIGRIS_TILES : ModBlocks.LIMEWASH);
                }
            });
        }
        plan.fill(X, FLOOR + 1, TOWER, X, FLOOR + height - 2, TOWER, Blocks.SEA_LANTERN);
    }

    private static void drawBridge(Blueprint plan) {
        for (int x = 14; x <= X - 8; x++) {
            double middle = (x - 19.0) / 5.4;
            int under = (int) Math.round(3.6 - 3.6 * Math.sqrt(Math.max(0.0, 1.0 - middle * middle)));
            for (int z = -2; z <= 2; z++) {
                if (Math.hypot(x, z) <= 13.4) {
                    continue;
                }
                boolean edge = Math.abs(z) == 2;
                plan.set(x, ROOM - 1, TOWER + z, edge ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.HARBOR_TILES);
                for (int down = 0; down < under; down++) {
                    plan.set(x, ROOM - 2 - down, TOWER + z, ModBlocks.LIMEWASH_BRICKS);
                }
                if (under == 0) {
                    plan.set(x, ROOM - 2, TOWER + z, edge ? stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, z > 0 ? Direction.NORTH : Direction.SOUTH, BlockHalf.TOP)
                            : ModBlocks.LIMEWASH_BRICKS.getDefaultState());
                }
                if (edge && x > 15) {
                    boolean post = x % 4 == 0;
                    plan.set(x, ROOM, TOWER + z, post ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.BRASS_RAILING);
                    if (post) {
                        plan.set(x, ROOM + 1, TOWER + z, ModBlocks.BRASS_LAMP);
                    }
                }
            }
        }
    }

    private static void drawRoom(Blueprint plan) {
        Mason.disc(OUTSIDE + 1.0, (x, z, distance) -> {
            int at = TOWER + z;
            if (distance <= OUTSIDE) {
                // Rings like the ways of the planets.
                boolean orbit = Math.abs(distance - 3.0) < 0.5 || Math.abs(distance - 5.8) < 0.5;
                plan.set(X + x, ROOM - 1, at, distance > INSIDE ? ModBlocks.LIMEWASH_BRICKS : orbit ? ModBlocks.BRASS_PLATING : Blocks.PURPLE_CONCRETE);
            }
            for (int up = 0; up < WALLS; up++) {
                boolean window = up >= 1 && up <= 2 && Math.toRadians(Mason.apart(Math.round(Mason.bearing(x, z) / 45.0) * 45.0, Mason.bearing(x, z))) * distance < 1.3;
                if (distance > INSIDE && distance <= OUTSIDE) {
                    plan.set(X + x, ROOM + up, at, window ? ModBlocks.LEADED_SEAGLASS : up == WALLS - 1 ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.LIMEWASH);
                } else if (distance <= INSIDE) {
                    plan.erase(X + x, ROOM + up, at);
                }
            }
            if (distance > INSIDE - 0.6) {
                plan.set(X + x, ROOM + WALLS, at, distance > OUTSIDE ? ModBlocks.BRASS_PLATING : ModBlocks.LIMEWASH_BRICKS);
            }
        });
        for (int up = 0; up < 3; up++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(z) == 2) {
                    plan.set(X - 8, ROOM + up, TOWER + z, ModBlocks.LIMEWASH_PILLAR);
                }
                for (int x = X - 7; x <= X - 6 && Math.abs(z) < 2; x++) {
                    plan.erase(x, ROOM + up, TOWER + z);
                }
            }
        }
        HouseDoorBlock.draw(plan, ModBlocks.HOUSE_DOORS.get(House.COMET), X - 8, ROOM, TOWER, Direction.WEST);
    }

    private static void drawDome(Blueprint plan) {
        int foot = ROOM + WALLS + 1;
        Mason.roof(plan, X - 10, TOWER - 10, X + 10, TOWER + 10, foot, (x, z) -> Mason.dome(Math.hypot(x - X, z - TOWER), DOME, DOME_HEIGHT),
                (x, z) -> Math.abs(x - X) == 2 && z < TOWER + 2 ? Mason.BRASS : Mason.TILES);
        // A night sky on the inside.
        Mason.disc(DOME - 1.0, (x, z, distance) -> {
            int top = (int) Math.round(Mason.dome(distance, DOME - 0.9, DOME_HEIGHT - 1.0));
            int next = (int) Math.round(Mason.dome(distance + 1.0, DOME - 0.9, DOME_HEIGHT - 1.0));
            for (int up = Math.max(0, Math.min(top, next + 1) - 1); up < top; up++) {
                plan.set(X + x, foot + up, TOWER + z, Mason.speck(x, up, z) == 0 ? Blocks.SEA_LANTERN : Blocks.PURPLE_CONCRETE);
            }
        });
        // The slot for the telescope.
        for (int x = -1; x <= 1; x++) {
            for (int z = -10; z <= 0; z++) {
                for (int up = 1; up <= 9; up++) {
                    if (up > 2 || z < -7) {
                        plan.erase(X + x, foot + up, TOWER + z);
                    }
                }
            }
        }
    }

    /** It rests on a stand in the middle of the room and looks out through the slot, to the front of the academy. */
    private static void drawTelescope(Blueprint plan) {
        plan.fill(X, ROOM, TOWER, X, ROOM + 2, TOWER, ModBlocks.LIMEWASH_BRICKS).set(X, ROOM + 3, TOWER, ModBlocks.BRASS_PLATING);
        for (int i = -1; i <= 9; i++) {
            Block tube = i % 3 == 2 ? ModBlocks.VERDIGRIS_TILES : ModBlocks.BRASS_PLATING;
            plan.set(X, ROOM + 4 + i, TOWER - i, i == 9 ? ModBlocks.LEADED_SEAGLASS : tube).set(X, ROOM + 5 + i, TOWER - i, i == 9 ? ModBlocks.LEADED_SEAGLASS : tube);
        }
        plan.set(X, ROOM, TOWER + 1, stairs(ModBlocks.DECK_STAIRS, Direction.NORTH));
    }

    private static void furnish(Blueprint plan) {
        for (int side : new int[]{-1, 1}) {
            for (int x : new int[]{0, 3}) {
                Mason.bed(plan, House.COMET, X + x, ROOM, TOWER + side * 5, side > 0 ? Direction.SOUTH : Direction.NORTH);
            }
            plan.set(X + 6, ROOM, TOWER + side * 2, Blocks.BOOKSHELF).set(X + 6, ROOM + 1, TOWER + side * 2, ModBlocks.BRASS_LAMP);
            plan.set(X + 4, ROOM, TOWER + side * 2, facing(ModBlocks.ARMCHAIRS.get(House.COMET), Direction.WEST));
            plan.set(X - 3, ROOM, TOWER + side * 4, facing(ModBlocks.ARMCHAIRS.get(House.COMET), side > 0 ? Direction.NORTH : Direction.SOUTH));
            plan.chest(X - 5, ROOM, TOWER + side * 4, Direction.EAST, ModChests.ACADEMY);
        }
        plan.set(X + 7, ROOM + 3, TOWER, facing(ModBlocks.SHIELDS.get(House.COMET), Direction.WEST));
        plan.set(X + 6, ROOM, TOWER, facing(ModBlocks.BRASS_TELESCOPE, Direction.EAST));
        for (Direction side : Direction.Type.HORIZONTAL) {
            plan.set(X + side.getOffsetX() * 4, ROOM + 4, TOWER + side.getOffsetZ() * 4, Mason.light(11));
        }
    }
}
