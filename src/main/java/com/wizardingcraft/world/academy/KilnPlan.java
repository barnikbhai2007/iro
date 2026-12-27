package com.wizardingcraft.world.academy;

import com.wizardingcraft.block.MagicalCauldronBlock;
import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Mason;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import static com.wizardingcraft.world.academy.AcademyPlan.FLOOR;
import static com.wizardingcraft.world.academy.AcademyPlan.TOWER;
import static com.wizardingcraft.world.build.Mason.facing;
import static com.wizardingcraft.world.build.Mason.stairs;

/** A bottle-shaped kiln of brick: brews are cooked on its ground floor, and above it, around a great fire, lives House Kiln. */
public final class KilnPlan {
    static final int X = -30;
    private static final int LOFT = LighthousePlan.LOWER_GALLERY;
    private static final double BELLY = 9.6;
    private static final double NECK = 3.4;
    private static final int SHOULDER = 11;
    private static final int THROAT = 24;
    private static final int TOP = 31;
    private static final double INSIDE = BELLY - 1.2;
    public static final BlockPos STILLROOM_WELL = new BlockPos(X + 4, FLOOR, TOWER - 4);
    /** Between the armchairs, under the shield. */
    public static final BlockPos LOFT_WELL = new BlockPos(X - 5, LOFT, TOWER);

    private KilnPlan() {
    }

    private static double outer(int up) {
        if (up <= SHOULDER) {
            return BELLY;
        }
        if (up >= THROAT) {
            return up >= TOP - 1 ? NECK + 0.8 : NECK;
        }
        double share = (double) (up - SHOULDER) / (THROAT - SHOULDER);
        return NECK + (BELLY - NECK) * (0.5 + 0.5 * Math.cos(Math.PI * share));
    }

    static void draw(Blueprint plan) {
        for (int up = 0; up <= TOP; up++) {
            drawLayer(plan, up);
        }
        drawFloors(plan);
        drawLink(plan);
        drawStillroom(plan);
        drawLoft(plan);
        drawChimney(plan);
    }

    private static void drawLayer(Blueprint plan, int up) {
        double outside = outer(up);
        // The next layer rests on this one, so the wall must reach under it.
        double inside = Math.min(outside - 1.2, outer(up + 1) - 1.0);
        Mason.disc(outside, (x, z, distance) -> {
            int at = TOWER + z;
            if (distance > inside) {
                boolean window = up >= 2 && up <= 3 || up >= 8 && up <= 10;
                boolean lights = window && Math.toRadians(Mason.apart(Math.round(Mason.bearing(x, z) / 45.0) * 45.0, Mason.bearing(x, z))) * distance < 0.8;
                if (lights && distance > outside - 1.0) {
                    plan.set(X + x, FLOOR + up, at, up < 5 ? ModBlocks.LEADED_SEAGLASS : Blocks.ORANGE_STAINED_GLASS);
                } else if (!lights) {
                    plan.set(X + x, FLOOR + up, at, brick(x, up, z));
                }
            } else {
                plan.erase(X + x, FLOOR + up, at);
            }
        });
    }

    private static Block brick(int x, int up, int z) {
        if (up < 2) {
            return Mason.weathered(x, up, z);
        }
        if (up == 5 || up == 6) {
            return ModBlocks.LIMEWASH_BRICKS;
        }
        return up == 13 || up == 18 || up == THROAT || up >= TOP - 1 ? Blocks.POLISHED_DEEPSLATE : Blocks.BRICKS;
    }

    private static void drawFloors(Blueprint plan) {
        Mason.disc(INSIDE + 0.4, (x, z, distance) -> {
            plan.set(X + x, FLOOR - 1, TOWER + z, (x + z & 1) == 0 ? ModBlocks.HARBOR_TILES : ModBlocks.SALTWORN_BRICKS);
            Block boards = distance < 2.6 ? Blocks.POLISHED_DEEPSLATE : distance > INSIDE - 0.9 ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.DECK_PLANKS;
            plan.set(X + x, LOFT - 1, TOWER + z, boards);
            if (distance > 3.3 && distance < 6.4) {
                plan.set(X + x, LOFT, TOWER + z, distance < 4.3 || distance > 5.4 ? Blocks.ORANGE_CARPET : Blocks.YELLOW_CARPET);
            }
        });
    }

    /** Two passages, one above the other, between the lighthouse and the kiln. */
    private static void drawLink(Blueprint plan) {
        for (int x = X + 8; x <= -14; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean kiln = Math.hypot(x - X, z) <= BELLY - 1.2;
                boolean tower = Math.hypot(x, z) <= 14.4;
                if (kiln || tower) {
                    continue;
                }
                boolean wall = Math.abs(z) == 3;
                int at = TOWER + z;
                plan.set(x, FLOOR - 1, at, ModBlocks.HARBOR_TILES).set(x, LOFT - 1, at, wall ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.DECK_PLANKS);
                for (int up = 0; up < 11; up++) {
                    if (up == 5) {
                        continue;
                    }
                    boolean window = wall && (x - X) % 3 == 0 && (up == 1 || up == 2 || up == 7 || up == 8);
                    if (wall) {
                        plan.set(x, FLOOR + up, at, window ? ModBlocks.LEADED_SEAGLASS_PANE : up < 2 ? Mason.weathered(x, up, z) : ModBlocks.LIMEWASH);
                    } else if (up == 10) {
                        plan.set(x, FLOOR + up, at, Math.abs(z) == 2 ? ModBlocks.LIMEWASH_BRICKS : ModBlocks.DECK_PLANKS);
                    } else {
                        plan.erase(x, FLOOR + up, at);
                    }
                }
            }
        }
        // The doorway into the kiln itself.
        for (int x = X + 6; x <= X + 9; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int up = 0; up < 3; up++) {
                    plan.erase(x, FLOOR + up, TOWER + z).erase(x, LOFT + up, TOWER + z);
                }
            }
        }
        Mason.roof(plan, X + 9, TOWER - 4, -14, TOWER + 4, FLOOR + 11, (x, z) -> Math.hypot(x, z - TOWER) <= 14.4 || Math.hypot(x - X, z - TOWER) < BELLY ? 0.0
                : Mason.dome(Math.abs(z - TOWER), 4.6, 3.2), (x, z) -> Mason.TILES);
        for (int x : new int[]{-20, -16}) {
            plan.set(x, FLOOR + 4, TOWER, Mason.hangingLamp()).set(x, FLOOR + 9, TOWER, Mason.hangingLamp());
        }
    }

    /** Shelves around the wall, bundles of herbs under the ceiling and three cauldrons. */
    private static void drawStillroom(Blueprint plan) {
        for (int turn = 0; turn < 24; turn++) {
            double angle = Math.toRadians(turn * 15.0);
            int x = (int) Math.round((INSIDE - 0.7) * Math.sin(angle));
            int z = -(int) Math.round((INSIDE - 0.7) * Math.cos(angle));
            boolean doorway = x > 4 && Math.abs(z) < 3;
            if (!doorway && plan.at(X + x, FLOOR, TOWER + z) == null) {
                plan.set(X + x, FLOOR, TOWER + z, facing(ModBlocks.STILLROOM_SHELF, LighthousePlan.inwards(x, z)));
            }
        }
        for (int i = 0; i < 3; i++) {
            int z = TOWER - 4 + i * 4;
            plan.set(X - 3, FLOOR - 1, z, Blocks.MAGMA_BLOCK).set(X - 3, FLOOR, z,
                    ModBlocks.MAGICAL_CAULDRON.getDefaultState().with(MagicalCauldronBlock.CONTENTS, MagicalCauldronBlock.Contents.WATER));
            plan.set(X - 1, FLOOR + 4, z, ModBlocks.HERB_RACK).set(X + 2, FLOOR + 4, z, ModBlocks.HERB_RACK);
        }
        plan.set(X, FLOOR, TOWER - 5, Blocks.BREWING_STAND).set(X + 1, FLOOR, TOWER - 5, ModBlocks.HARBOR_CRATE).set(X, FLOOR, TOWER + 5, ModBlocks.HARBOR_CRATE)
                .set(X + 1, FLOOR, TOWER + 5, Blocks.BREWING_STAND);
        plan.set(STILLROOM_WELL.getX(), FLOOR, STILLROOM_WELL.getZ(), ModBlocks.TIDEWELL);
        plan.resident(X - 5, FLOOR, TOWER, 270.0F, ModEntities.TOBIAH_FENN);
        plan.set(X, FLOOR + 4, TOWER, Mason.hangingLamp()).set(X - 5, FLOOR + 4, TOWER, Mason.hangingLamp());
    }

    /** The common room of House Kiln. */
    private static void drawLoft(Blueprint plan) {
        Mason.disc(2.5, (x, z, distance) -> {
            plan.set(X + x, LOFT - 1, TOWER + z, Blocks.POLISHED_DEEPSLATE);
            if (distance < 1.6) {
                plan.set(X + x, LOFT, TOWER + z, Blocks.CAMPFIRE);
            } else {
                Direction fire = LighthousePlan.inwards(x, z);
                plan.set(X + x, LOFT, TOWER + z, Math.abs(x) == Math.abs(z) ? Blocks.BRICKS.getDefaultState() : stairs(Blocks.BRICK_STAIRS, fire, BlockHalf.BOTTOM));
            }
        });
        for (Direction side : Direction.Type.HORIZONTAL) {
            Direction across = side.rotateYClockwise();
            for (int i : new int[]{-1, 1}) {
                plan.set(X + side.getOffsetX() * 5 + across.getOffsetX() * i * 2, LOFT, TOWER + side.getOffsetZ() * 5 + across.getOffsetZ() * i * 2,
                        facing(ModBlocks.ARMCHAIRS.get(House.KILN), side.getOpposite()));
            }
        }
        for (int side : new int[]{-1, 1}) {
            for (int x : new int[]{-3, -1, 1, 3}) {
                Mason.bed(plan, House.KILN, X + x, LOFT, TOWER + side * 6, side > 0 ? Direction.SOUTH : Direction.NORTH);
            }
            plan.set(X - 7, LOFT + 4, TOWER + side * 3, facing(ModBlocks.BANNERS.get(House.KILN), Direction.EAST));
            plan.set(X + 6, LOFT, TOWER + side * 4, ModBlocks.BRASS_BRAZIER).set(X - 6, LOFT, TOWER + side * 4, Blocks.BOOKSHELF)
                    .set(X - 6, LOFT + 1, TOWER + side * 4, ModBlocks.BRASS_LAMP);
        }
        plan.set(X - 7, LOFT + 4, TOWER, facing(ModBlocks.SHIELDS.get(House.KILN), Direction.EAST)).set(LOFT_WELL.getX(), LOFT, LOFT_WELL.getZ(), ModBlocks.TIDEWELL);
        // The wall is where the shield hangs, whatever the windows think.
        plan.set(X - 8, LOFT + 4, TOWER, Blocks.BRICKS).set(X - 8, LOFT + 4, TOWER - 3, Blocks.BRICKS).set(X - 8, LOFT + 4, TOWER + 3, Blocks.BRICKS);
        for (int turn = 0; turn < 4; turn++) {
            double angle = Math.toRadians(45.0 + turn * 90.0);
            plan.set(X + (int) Math.round(6.0 * Math.sin(angle)), LOFT + 4, TOWER + (int) Math.round(6.0 * Math.cos(angle)), Mason.light(13));
        }
    }

    /** Smoke rises from the top for everybody to see. */
    private static void drawChimney(Blueprint plan) {
        int hearth = FLOOR + TOP - 3;
        Mason.disc(NECK - 1.2, (x, z, distance) -> {
            plan.set(X + x, hearth, TOWER + z, Blocks.HAY_BLOCK);
            plan.set(X + x, hearth + 1, TOWER + z, distance < 1.1 ? Blocks.CAMPFIRE.getDefaultState().with(CampfireBlock.SIGNAL_FIRE, true) : Blocks.MAGMA_BLOCK.getDefaultState());
        });
    }
}
