package com.wizardingcraft.world.academy;

import com.wizardingcraft.block.HouseDoorBlock;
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
import net.minecraft.util.math.MathHelper;

import static com.wizardingcraft.world.academy.AcademyPlan.FLOOR;
import static com.wizardingcraft.world.academy.AcademyPlan.TOWER;
import static com.wizardingcraft.world.build.Mason.facing;
import static com.wizardingcraft.world.build.Mason.stairs;

/**
 * The great lighthouse. The Clockwork Stair turns in its lower half and leads to two galleries, a ramp winds up along the
 * wall in the upper half, and on top burns the Great Lamp behind a balcony with a telescope.
 */
public final class LighthousePlan {
    static final int LOWER_GALLERY = FLOOR + 6;
    static final int LANDING = FLOOR + 12;
    static final int UPPER_GALLERY = FLOOR + 18;
    /** The balcony around the lamp. */
    static final int GALLERY = FLOOR + 44;

    private static final double WALL = 2.0;
    private static final double GALLERY_EDGE = 9.3;
    private static final double RAMP_STARTS = 22.0;
    private static final double RAMP_TURNS = 318.0;
    private static final double RAMP_WIDTH = 3.2;
    private static final double BALCONY = 16.2;
    private static final double LAMP_ROOM = 10.4;
    private static final int DOME_FOOT = GALLERY + 10;
    public static final BlockPos WELL = new BlockPos(-4, GALLERY, TOWER - 12);

    private LighthousePlan() {
    }

    /** The radius inside the wall. The tower gets slimmer twice on its way up. */
    private static double inner(int y) {
        return y < FLOOR + 24 ? 12.4 : y < FLOOR + 34 ? 11.4 : 10.4;
    }

    static void draw(Blueprint plan) {
        drawPorch(plan);
        for (int y = FLOOR - 1; y < GALLERY - 1; y++) {
            drawWall(plan, y);
        }
        drawFloors(plan);
        drawRamp(plan);
        drawShaft(plan);
        drawWindows(plan);
        drawPassages(plan);
        drawBalcony(plan);
        drawLampRoom(plan);
        furnish(plan);
    }

    /** The thick masonry between the hall and the tower. */
    private static void drawPorch(Blueprint plan) {
        for (int x = -14; x <= 14; x++) {
            for (int z = 43; z <= 50; z++) {
                if (Math.hypot(x, z - TOWER) < 13.0) {
                    continue;
                }
                for (int up = 0; up < 9; up++) {
                    plan.set(x, FLOOR + up, z, up < 2 ? Mason.weathered(x, up, z) : ModBlocks.LIMEWASH);
                }
                plan.set(x, FLOOR + 9, z, stairs(ModBlocks.VERDIGRIS_TILE_STAIRS, x > 0 ? Direction.WEST : Direction.EAST));
            }
        }
    }

    private static void drawWall(Blueprint plan, int y) {
        double inside = inner(y);
        int up = y - FLOOR;
        double outside = inside + WALL + (up < 3 ? 0.9 : 0.0);
        Mason.disc(outside + 1.0, (x, z, distance) -> {
            int at = TOWER + z;
            if (distance > outside) {
                // Where the wall steps back, a skirt of copper throws off the rain.
                boolean step = up == 3 || inner(y - 1) > inside;
                if (step && distance <= outside + 0.95) {
                    plan.set(x, y, at, stairs(ModBlocks.VERDIGRIS_TILE_STAIRS, inwards(x, z)));
                }
            } else if (distance > inside) {
                plan.set(x, y, at, wall(x, y, z, distance > inside + 1.0));
            } else if (up < 0) {
                plan.set(x, y, at, floorTile(x, z));
            } else {
                plan.erase(x, y, at);
            }
        });
    }

    private static Block wall(int x, int y, int z, boolean outer) {
        int up = y - FLOOR;
        if (up < 3) {
            return Mason.weathered(x, up, z);
        }
        // One broad band of copper green winds around the whole tower.
        double turn = MathHelper.fractionalPart((up - 3) / 24.0 + Mason.bearing(x, z) / 360.0 + 0.34);
        if (outer && turn < 0.2 && up < 42) {
            return ModBlocks.VERDIGRIS_TILES;
        }
        return up == 23 || up == 33 || up > 40 ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.LIMEWASH;
    }

    static Direction inwards(int x, int z) {
        return Math.abs(x) > Math.abs(z) ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH;
    }

    /** A compass rose, light on one side of every point and dark on the other. */
    private static Block floorTile(int x, int z) {
        double distance = Math.hypot(x, z);
        for (int point = 0; point < 8; point++) {
            double angle = Math.toRadians(point * 45.0);
            double out = x * Math.sin(angle) - z * Math.cos(angle);
            double across = x * Math.cos(angle) + z * Math.sin(angle);
            double length = point % 2 == 0 ? 11.0 : 7.5;
            if (out > 0.0 && Math.abs(across) <= (length - out) * 0.24) {
                return across >= 0.0 ? Blocks.PRISMARINE_BRICKS : ModBlocks.LIMEWASH;
            }
        }
        return distance > 11.4 ? ModBlocks.BRASS_PLATING : ModBlocks.HARBOR_TILES;
    }

    private static void drawFloors(Blueprint plan) {
        Mason.disc(12.4, (x, z, distance) -> {
            int at = TOWER + z;
            if (distance > GALLERY_EDGE) {
                boolean edge = distance < GALLERY_EDGE + 1.0;
                plan.set(x, LOWER_GALLERY - 1, at, edge ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.DECK_PLANKS);
                plan.set(x, UPPER_GALLERY - 1, at, edge ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.HARBOR_TILES);
                boolean bracket = distance > 11.4 && Math.round(Mason.bearing(x, z)) % 30 < 5;
                if (bracket) {
                    plan.set(x, LOWER_GALLERY - 2, at, stairs(ModBlocks.DECK_STAIRS, inwards(x, z).getOpposite(), BlockHalf.TOP));
                    plan.set(x, UPPER_GALLERY - 2, at, stairs(ModBlocks.DECK_STAIRS, inwards(x, z).getOpposite(), BlockHalf.TOP));
                }
            } else if (distance <= 3.5) {
                plan.set(x, LANDING - 1, at, distance > 2.6 ? ModBlocks.BRASS_PLATING : ModBlocks.DECK_PLANKS);
            }
        });
        for (int turn = 0; turn < 8; turn++) {
            double angle = Math.toRadians(turn * 45.0 + 22.5);
            int x = (int) Math.round(11.0 * Math.sin(angle));
            int z = TOWER - (int) Math.round(11.0 * Math.cos(angle));
            plan.set(x, LOWER_GALLERY - 2, z, Mason.hangingLamp()).set(x, UPPER_GALLERY - 2, z, Mason.hangingLamp());
        }
    }

    /** How high the ramp is in a direction, or -1 where there is none. */
    private static double rise(double bearing) {
        double turned = MathHelper.floorMod(bearing - RAMP_STARTS, 360.0);
        return turned > RAMP_TURNS ? -1.0 : UPPER_GALLERY + (GALLERY - UPPER_GALLERY) * turned / RAMP_TURNS;
    }

    private static void drawRamp(Blueprint plan) {
        Mason.disc(12.4, (x, z, distance) -> {
            double height = rise(Mason.bearing(x, z));
            double edge = inner((int) height);
            if (height < 0.0 || distance > edge || distance <= edge - RAMP_WIDTH - 1.0) {
                return;
            }
            int at = TOWER + z;
            if (distance <= edge - RAMP_WIDTH) {
                int top = MathHelper.ceil(height);
                plan.fill(x, top - 1, at, x, top, at, ModBlocks.LIMEWASH_BRICKS);
                return;
            }
            int halves = (int) Math.round(height * 2.0);
            plan.set(x, halves / 2 - 1, at, ModBlocks.LIMEWASH_BRICKS);
            if (halves % 2 == 1) {
                plan.set(x, halves / 2, at, ModBlocks.LIMEWASH_BRICK_SLAB);
            }
        });
    }

    /** A glass pipe full of light, from the cellar to the lamp. */
    private static void drawShaft(Blueprint plan) {
        plan.set(0, FLOOR, TOWER, facing(ModBlocks.CLOCKWORK_STAIR, Direction.NORTH));
        for (int y = FLOOR; y < GALLERY; y++) {
            boolean band = (y - FLOOR) % 6 == 5 || y == FLOOR;
            if (y > FLOOR) {
                plan.set(0, y, TOWER, band ? ModBlocks.BRASS_PLATING : Blocks.SEA_LANTERN);
            }
            for (Direction side : Direction.Type.HORIZONTAL) {
                plan.set(side.getOffsetX(), y, TOWER + side.getOffsetZ(), band ? ModBlocks.BRASS_PLATING : ModBlocks.LEADED_SEAGLASS);
            }
        }
    }

    private static void drawWindows(Blueprint plan) {
        for (int bearing = 45; bearing < 360; bearing += 90) {
            drawWindow(plan, bearing, FLOOR + 2, 3);
            drawWindow(plan, bearing, LOWER_GALLERY + 3, 5);
        }
        for (int bearing = (int) RAMP_STARTS + 10; bearing < RAMP_STARTS + RAMP_TURNS - 20; bearing += 30) {
            drawWindow(plan, bearing % 360, (int) rise(bearing % 360) + 2, 2);
        }
    }

    private static void drawWindow(Blueprint plan, double bearing, int foot, int height) {
        for (int y = foot; y < foot + height; y++) {
            int at = y;
            double inside = inner(y);
            Mason.disc(inside + WALL, (x, z, distance) -> {
                if (distance > inside && Math.toRadians(Mason.apart(Mason.bearing(x, z), bearing)) * distance < 0.8) {
                    if (distance > inside + 1.0) {
                        plan.set(x, at, TOWER + z, ModBlocks.LEADED_SEAGLASS);
                    } else {
                        plan.erase(x, at, TOWER + z);
                    }
                }
            });
        }
    }

    private static void drawPassages(Blueprint plan) {
        // From the hall, to the left and to the right of the dais.
        for (int side : new int[]{-1, 1}) {
            for (int out = 8; out <= 10; out++) {
                int x = side * out;
                for (int z = 42; Math.hypot(x, z - TOWER) > 12.4; z++) {
                    plan.set(x, FLOOR - 1, z, ModBlocks.HARBOR_TILES);
                    for (int up = 0; up < (out == 9 ? 5 : 4); up++) {
                        plan.erase(x, FLOOR + up, z);
                    }
                }
            }
            plan.set(side * 9, FLOOR + 4, 45, Mason.hangingLamp());
        }
        drawDoorway(plan, Direction.WEST, FLOOR);
        drawDoorway(plan, Direction.EAST, FLOOR);
        drawDoorway(plan, Direction.SOUTH, FLOOR);
        drawDoorway(plan, Direction.WEST, LOWER_GALLERY);
        drawDoorway(plan, Direction.EAST, LOWER_GALLERY);
        drawDoorway(plan, Direction.SOUTH, LOWER_GALLERY);
        drawDoorway(plan, Direction.EAST, UPPER_GALLERY);
        drawDoorway(plan, Direction.WEST, UPPER_GALLERY);
        // The Houses that live next to the tower.
        HouseDoorBlock.draw(plan, ModBlocks.HOUSE_DOORS.get(House.KILN), -13, LOWER_GALLERY, TOWER, Direction.EAST);
        HouseDoorBlock.draw(plan, ModBlocks.HOUSE_DOORS.get(House.BRIAR), 0, FLOOR, TOWER + 13, Direction.NORTH);
        drawLookout(plan, Direction.SOUTH, LOWER_GALLERY);
        drawLookout(plan, Direction.WEST, UPPER_GALLERY);
    }

    /** An opening three wide and three high through the wall, with a frame of white stone. */
    private static void drawDoorway(Blueprint plan, Direction side, int level) {
        Direction across = side.rotateYClockwise();
        for (int out = 12; out <= 15; out++) {
            for (int i = -2; i <= 2; i++) {
                int x = side.getOffsetX() * out + across.getOffsetX() * i;
                int z = side.getOffsetZ() * out + across.getOffsetZ() * i;
                if (Math.hypot(x, z) <= 12.4) {
                    continue;
                }
                plan.set(x, level - 1, TOWER + z, ModBlocks.HARBOR_TILES);
                for (int up = 0; up < 4; up++) {
                    if (Math.abs(i) == 2 || up == 3) {
                        plan.set(x, level + up, TOWER + z, up == 3 ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.LIMEWASH_PILLAR);
                    } else {
                        plan.erase(x, level + up, TOWER + z);
                    }
                }
            }
        }
        for (int i : new int[]{-3, 3}) {
            House house = House.values()[(side.getHorizontal() + (i > 0 ? 1 : 0)) % 4];
            plan.set(side.getOffsetX() * 12 + across.getOffsetX() * i, level + 3, TOWER + side.getOffsetZ() * 12 + across.getOffsetZ() * i,
                    facing(ModBlocks.SHIELDS.get(house), side.getOpposite()));
        }
    }

    /** A small half-round balcony before a doorway. */
    private static void drawLookout(Blueprint plan, Direction side, int level) {
        int middleX = side.getOffsetX() * 15;
        int middleZ = side.getOffsetZ() * 15;
        Mason.disc(4.3, (i, j, distance) -> {
            int x = middleX + i;
            int z = middleZ + j;
            if (Math.hypot(x, z) > 14.4) {
                plan.set(x, level - 1, TOWER + z, ModBlocks.LIMEWASH_BRICKS);
                if (distance <= 3.2) {
                    plan.set(x, level - 2, TOWER + z, ModBlocks.LIMEWASH_BRICKS);
                }
                if (Mason.isRim(i, j, 4.3)) {
                    plan.set(x, level, TOWER + z, ModBlocks.BRASS_RAILING);
                }
            }
        });
    }

    private static void drawBalcony(Blueprint plan) {
        Mason.disc(BALCONY, (x, z, distance) -> {
            int at = TOWER + z;
            double ramp = rise(Mason.bearing(x, z));
            boolean stairwell = ramp > GALLERY - 3.4 && distance > LAMP_ROOM - RAMP_WIDTH && distance <= LAMP_ROOM;
            if (!stairwell) {
                boolean shaft = distance <= 1.0;
                plan.set(x, GALLERY - 1, at, shaft ? ModBlocks.BRASS_PLATING : distance > BALCONY - 1.0 ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.DECK_PLANKS);
            }
            if (distance > 12.4 && distance <= 14.6) {
                plan.set(x, GALLERY - 2, at, ModBlocks.LIMEWASH_BRICKS);
            }
            if (distance > 12.4 && distance <= 13.4) {
                plan.set(x, GALLERY - 3, at, stairs(ModBlocks.LIMEWASH_BRICK_STAIRS, inwards(x, z), BlockHalf.TOP));
            }
            if (Mason.isRim(x, z, BALCONY)) {
                plan.set(x, GALLERY, at, ModBlocks.BRASS_RAILING);
                // None at the front, where the telescope looks out.
                long bearing = Math.round(Mason.bearing(x, z));
                if (bearing > 20 && bearing < 340 && bearing % 45 < 3) {
                    plan.set(x, GALLERY, at, ModBlocks.LIMEWASH_BRICKS).set(x, GALLERY + 1, at, ModBlocks.BRASS_LAMP);
                }
            }
            // A railing around the place where the ramp comes up.
            boolean beside = distance > LAMP_ROOM - RAMP_WIDTH - 1.0 && distance <= LAMP_ROOM - RAMP_WIDTH;
            if (beside && ramp > GALLERY - 4.2) {
                plan.set(x, GALLERY, at, ModBlocks.BRASS_RAILING);
            }
        });
        plan.set(0, GALLERY, TOWER - 15, facing(ModBlocks.BRASS_TELESCOPE, Direction.NORTH)).set(WELL.getX(), GALLERY, WELL.getZ(), ModBlocks.TIDEWELL);
    }

    private static void drawLampRoom(Blueprint plan) {
        Mason.disc(LAMP_ROOM + 1.0, (x, z, distance) -> {
            if (distance <= LAMP_ROOM) {
                return;
            }
            double bearing = Mason.bearing(x, z);
            boolean pillar = Mason.apart(Math.round(bearing / 30.0) * 30.0 + 15.0, bearing) < 3.2 || Mason.apart(Math.round(bearing / 30.0) * 30.0 - 15.0, bearing) < 3.2;
            boolean door = Math.min(Math.abs(x), Math.abs(z)) <= 1;
            for (int up = 0; up < 9; up++) {
                if (door && up < 3) {
                    continue;
                }
                Block block = up == 8 || up == 0 ? ModBlocks.VERDIGRIS_TILES : pillar || up == 4 ? ModBlocks.BRASS_PLATING : ModBlocks.LEADED_SEAGLASS;
                plan.set(x, GALLERY + up, TOWER + z, block);
            }
        });
        Mason.disc(12.8, (x, z, distance) -> {
            if (distance > LAMP_ROOM - 1.0) {
                plan.set(x, GALLERY + 9, TOWER + z, distance > 11.8 ? ModBlocks.BRASS_PLATING : ModBlocks.VERDIGRIS_TILES);
            }
        });
        Mason.roof(plan, -13, TOWER - 13, 13, TOWER + 13, DOME_FOOT, (x, z) -> Mason.dome(Math.hypot(x, z - TOWER), 12.2, 9.5), (x, z) -> {
            double bearing = Mason.bearing(x, z - TOWER);
            double off = Mason.apart(Math.round(bearing / 45.0) * 45.0, bearing);
            return Math.toRadians(off) * Math.hypot(x, z - TOWER) < 0.7 ? Mason.BRASS : Mason.TILES;
        });
        int top = DOME_FOOT + 10;
        plan.set(0, top, TOWER, ModBlocks.BRASS_PLATING).set(0, top + 1, TOWER, ModBlocks.LIMEWASH_BRICK_WALL).set(0, top + 2, TOWER, ModBlocks.BRASS_PLATING)
                .set(0, top + 3, TOWER, Blocks.LIGHTNING_ROD);
        // The lamp on its stand.
        Mason.disc(1.5, (x, z, distance) -> plan.set(x, GALLERY, TOWER + z, ModBlocks.SALTWORN_BRICKS));
        plan.set(0, GALLERY + 1, TOWER, ModBlocks.GREAT_LAMP);
    }

    private static void furnish(Blueprint plan) {
        BlockState light = Mason.light(12);
        for (int level : new int[]{FLOOR + 3, LOWER_GALLERY + 3, UPPER_GALLERY + 3, FLOOR + 30, FLOOR + 38, GALLERY + 4}) {
            for (Direction side : Direction.Type.HORIZONTAL) {
                int x = side.getOffsetX() * 7;
                int z = TOWER + side.getOffsetZ() * 7;
                if (plan.at(x, level, z) == null) {
                    plan.set(x, level, z, light);
                }
            }
        }
        for (int i : new int[]{-1, 1}) {
            for (int j : new int[]{-1, 1}) {
                plan.set(i * 10, FLOOR, TOWER + j * 7, ModBlocks.HARBOR_CRATE).set(i * 7, FLOOR, TOWER + j * 10, Mason.leaves(Blocks.FLOWERING_AZALEA_LEAVES));
                plan.set(i * 10, LOWER_GALLERY, TOWER + j * 6, ModBlocks.ROPE_COIL).set(i * 6, UPPER_GALLERY, TOWER + j * 10, ModBlocks.HARBOR_CRATE);
            }
        }
    }
}
