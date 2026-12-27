package com.wizardingcraft.world.market;

import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Furnishings;
import com.wizardingcraft.world.build.Mason;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.util.math.Direction;

import java.util.function.Consumer;

import static com.wizardingcraft.world.build.Mason.beam;
import static com.wizardingcraft.world.build.Mason.facing;
import static com.wizardingcraft.world.build.Mason.stairs;

/**
 * A narrow harbour house: a shop below, and above it storeys that lean out over the street. Its front looks north, and the first
 * layer above the paving is 0.
 *
 * @param name     what is written over the door
 * @param color    of the awnings and of the beds upstairs
 * @param storeys  above the shop
 * @param boards   what the storeys are clad with
 * @param openSide the side without a neighbour: 1 where x rises, -1 on the other
 * @param goods    furnishes the shop
 */
record ShopPlan(String name, House color, Roof roof, int storeys, Block boards, int openSide, Consumer<Blueprint> goods) {
    /** From the middle of the house to its outer walls. */
    static final int HALF = 5;
    static final int DEPTH = 9;
    /** The row of the counter. */
    static final int COUNTER = 5;
    private static final int GROUND = 5;
    private static final int STOREY = 4;
    private static final int GOLD = 0xFFD97A;
    private static final float LETTERS = 1.7F;
    private static final Block POST = Blocks.STRIPPED_DARK_OAK_LOG;

    /** How the house ends at the top. */
    enum Roof {
        /** Steep, with the gable to the street. */
        GABLE,
        /** An old boat, turned over. */
        HULL,
        /** The long side to the street, with a dormer. */
        EAVES,
        /** A gable with a round turret at the corner. */
        TURRET
    }

    Blueprint draw() {
        Blueprint plan = new Blueprint();
        plan.clear(-HALF - 1, 0, -3, HALF + 1, 26, DEPTH + 1);
        drawShop(plan);
        for (int storey = 0; storey < storeys; storey++) {
            drawStorey(plan, storey);
        }
        drawRoof(plan);
        drawStairs(plan);
        goods.accept(plan);
        return plan;
    }

    /** The wall of a storey towards the street. Each leans out a little further than the one below. */
    private static int front(int storey) {
        return -1 - storey;
    }

    private void drawShop(Blueprint plan) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = 0; z <= DEPTH; z++) {
                boolean side = Math.abs(x) == HALF;
                boolean end = z == 0 || z == DEPTH;
                plan.set(x, -1, z, side || end ? ModBlocks.SALTWORN_BRICKS : ModBlocks.DECK_PLANKS);
                if (side && end) {
                    plan.fill(x, 0, z, x, GROUND - 1, z, POST);
                } else if (z == 0) {
                    drawFront(plan, x);
                } else if (side || end) {
                    boolean window = side && Integer.signum(x) == openSide && (z == 3 || z == 4);
                    plan.set(x, 0, z, Mason.weathered(x, 0, z)).fill(x, 1, z, x, 3, z, ModBlocks.LIMEWASH_BRICKS);
                    if (window) {
                        plan.fill(x, 1, z, x, 2, z, ModBlocks.LEADED_SEAGLASS_PANE);
                    }
                    plan.set(x, GROUND - 1, z, beam(POST, side ? Direction.Axis.Z : Direction.Axis.X));
                } else {
                    plan.set(x, GROUND - 1, z, ModBlocks.DECK_PLANKS);
                }
            }
            plan.set(x, GROUND - 1, -1, beam(POST, Direction.Axis.X));
        }
        for (int side : new int[]{-1, 1}) {
            plan.set(side * HALF, GROUND - 2, -1, stairs(ModBlocks.DECK_STAIRS, Direction.SOUTH, BlockHalf.TOP));
            for (int x = 2; x <= 4; x++) {
                plan.set(side * x, GROUND - 2, -1, facing(ModBlocks.AWNINGS.get(color), Direction.NORTH));
            }
        }
        plan.resident(0, GROUND - 1 + 0.29, -1.53, 180.0F, Furnishings.sign("shop.wizardingcraft." + name, LETTERS, GOLD));
        plan.set(0, 3, 3, Mason.hangingLamp()).set(-3, 3, COUNTER + 1, Mason.hangingLamp()).set(3, 3, COUNTER + 1, Mason.hangingLamp());
        plan.fill(-4, 0, COUNTER, 2, 0, COUNTER, beam(POST, Direction.Axis.X));
    }

    /** A door between two shop windows. */
    private static void drawFront(Blueprint plan, int x) {
        int out = Math.abs(x);
        if (out == 0) {
            BlockState door = Blocks.DARK_OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.SOUTH);
            plan.set(x, 0, 0, door).set(x, 1, 0, door.with(DoorBlock.HALF, DoubleBlockHalf.UPPER)).set(x, 2, 0, ModBlocks.LEADED_SEAGLASS_PANE)
                    .set(x, 3, 0, ModBlocks.DECK_PLANKS);
        } else if (out == 1) {
            plan.fill(x, 0, 0, x, 3, 0, POST);
        } else {
            plan.set(x, 0, 0, ModBlocks.DECK_PLANKS).fill(x, 1, 0, x, 2, 0, ModBlocks.LEADED_SEAGLASS_PANE).set(x, 3, 0, ModBlocks.DECK_PLANKS);
        }
        plan.set(x, GROUND - 1, 0, beam(POST, Direction.Axis.X));
    }

    private void drawStorey(Blueprint plan, int storey) {
        int foot = GROUND + storey * STOREY;
        int front = front(storey);
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = front; z <= DEPTH; z++) {
                boolean side = Math.abs(x) == HALF;
                boolean end = z == front || z == DEPTH;
                if (!side && !end) {
                    plan.set(x, foot + STOREY - 1, z, ModBlocks.DECK_PLANKS);
                    if (z <= 0) {
                        plan.set(x, foot - 1, z, ModBlocks.DECK_PLANKS);
                    }
                    continue;
                }
                boolean post = side && (end || z == 4) || end && Math.abs(x) == 2;
                plan.set(x, foot - 1, z, beam(POST, side && !end ? Direction.Axis.Z : Direction.Axis.X));
                plan.fill(x, foot, z, x, foot + STOREY - 2, z, post ? POST : boards);
                plan.set(x, foot + STOREY - 1, z, beam(POST, side && !end ? Direction.Axis.Z : Direction.Axis.X));
                boolean window = end && Math.abs(x) < 2 || side && Integer.signum(x) == openSide && (z == 2 || z == 6 || z == 7);
                if (window) {
                    plan.fill(x, foot + 1, z, x, foot + 2, z, ModBlocks.LEADED_SEAGLASS_PANE);
                }
            }
        }
        for (int x = -1; x <= 1; x++) {
            plan.set(x, foot, front - 1, Mason.leaves(Mason.speck(x, foot, HALF) < 9 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES));
        }
        for (int side : new int[]{-1, 1}) {
            if (storey > 0) {
                plan.set(side * HALF, foot - 2, front, stairs(ModBlocks.DECK_STAIRS, Direction.SOUTH, BlockHalf.TOP));
            }
        }
        plan.fill(-1, foot, 2, 1, foot, 4, Mason.carpet(color)).set(0, foot + STOREY - 2, 3, Mason.hangingLamp());
        if (storey == 0) {
            Mason.bed(plan, color, -3, foot, 7, Direction.SOUTH);
            plan.set(-4, foot, 8, ModBlocks.HARBOR_CRATE).set(-4, foot + 1, 8, ModBlocks.BRASS_LAMP).set(3, foot, 1, facing(ModBlocks.ARMCHAIRS.get(color), Direction.SOUTH))
                    .set(-4, foot, 1, Blocks.BOOKSHELF).set(-4, foot + 1, 1, Blocks.BOOKSHELF);
        } else {
            plan.set(-4, foot, 8, Blocks.BARREL).set(-3, foot, 8, Blocks.BARREL).set(-4, foot + 1, 8, ModBlocks.HARBOR_CRATE).set(-4, foot, 6, ModBlocks.ROPE_COIL)
                    .set(3, foot, 0, facing(ModBlocks.ARMCHAIRS.get(color), Direction.SOUTH));
        }
    }

    /** A ladder in the corner behind the counter. */
    private void drawStairs(Blueprint plan) {
        int top = GROUND + (storeys - 1) * STOREY;
        for (int y = 0; y < top; y++) {
            plan.set(4, y, DEPTH - 1, Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.NORTH));
        }
    }

    // Roofs.

    private Mason.Stone tiles() {
        return roof == Roof.HULL ? Mason.TIMBER : name.length() % 2 == 0 ? Mason.TILES : Mason.SLATE;
    }

    private void drawRoof(Blueprint plan) {
        int foot = GROUND + storeys * STOREY;
        int front = front(storeys - 1);
        double middle = (front + DEPTH) / 2.0;
        Mason.Surface surface = switch (roof) {
            case GABLE, TURRET -> (x, z) -> (HALF + 1.8 - Math.abs(x)) * 1.3;
            case HULL -> (x, z) -> Mason.dome(Math.abs(x), HALF + 1.7, 7.4);
            case EAVES -> (x, z) -> (DEPTH - middle + 1.8 - Math.abs(z - middle)) * 1.1;
        };
        Mason.roof(plan, -HALF - 1, front - 1, HALF + 1, DEPTH + 1, foot, surface, (x, z) -> tiles());
        boolean across = roof == Roof.EAVES;
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = front; z <= DEPTH; z++) {
                boolean wall = across ? Math.abs(x) == HALF : z == front || z == DEPTH;
                if (wall) {
                    int off = across ? (int) Math.round(Math.abs(z - middle)) : Math.abs(x);
                    int top = (int) Math.round(surface.at(x, z) * 2.0) / 2 - 1;
                    for (int y = 0; y < top; y++) {
                        boolean window = off <= 1 && (y == 2 || y == 3 && off == 0);
                        plan.set(x, foot + y, z, window ? ModBlocks.LEADED_SEAGLASS : off == 0 && y > 4 || y == 0 ? beam(POST, across ? Direction.Axis.Z : Direction.Axis.X).getBlock() : boards);
                    }
                }
            }
        }
        switch (roof) {
            case HULL -> drawKeel(plan, foot + 7, front);
            case EAVES -> drawDormer(plan, foot, front);
            case TURRET -> drawTurret(plan, foot, front);
            case GABLE -> plan.set(0, foot + 9, front - 1, Mason.stairs(tiles().stairs(), Direction.SOUTH));
        }
        if (roof != Roof.HULL) {
            drawChimney(plan, foot);
        }
    }

    /** The keel of the old boat sticks out over the street, with a lamp on it. */
    private static void drawKeel(Blueprint plan, int y, int front) {
        plan.fill(0, y, front - 2, 0, y, DEPTH + 2, beam(POST, Direction.Axis.Z)).set(0, y + 1, front - 2, POST).set(0, y - 1, front - 2, Mason.hangingLamp())
                .set(0, y + 1, DEPTH + 2, POST);
    }

    private void drawDormer(Blueprint plan, int foot, int front) {
        Mason.roof(plan, -3, front - 1, 3, front + 5, foot, (x, z) -> (3.4 - Math.abs(x)) * 1.25 + 1.6, (x, z) -> tiles());
        for (int x = -2; x <= 2; x++) {
            for (int y = 0; y <= 4 - Math.abs(x) && y < 4; y++) {
                plan.set(x, foot + y, front, Math.abs(x) == 2 ? POST : y == 1 || y == 2 ? ModBlocks.LEADED_SEAGLASS_PANE : boards);
            }
        }
    }

    private void drawTurret(Blueprint plan, int foot, int front) {
        int x = 4 * (openSide == 0 ? 1 : openSide);
        Mason.turret(plan, x, GROUND, front, foot - GROUND + 4, 2.1);
        Mason.disc(1.5, (i, j, distance) -> plan.set(x + i, GROUND - 1, front + j, ModBlocks.LIMEWASH_BRICKS));
        // The rooms keep their corner.
        for (int y = GROUND; y < foot; y++) {
            for (int i = -2; i <= 2; i++) {
                for (int z = front + 1; z <= front + 2; z++) {
                    if (Math.abs(x + i) < HALF && (y - GROUND) % STOREY != STOREY - 1) {
                        plan.erase(x + i, y, z);
                    }
                }
            }
        }
    }

    private static void drawChimney(Blueprint plan, int foot) {
        plan.fill(-3, foot, DEPTH - 2, -3, foot + 9, DEPTH - 2, Blocks.BRICKS).set(-3, foot + 10, DEPTH - 2, Blocks.CAMPFIRE.getDefaultState().with(CampfireBlock.SIGNAL_FIRE, false));
    }
}
