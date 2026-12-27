package com.wizardingcraft.world.realm;

import com.wizardingcraft.world.FieldPlan;
import com.wizardingcraft.world.SkerryRealm;
import com.wizardingcraft.world.academy.RockPlan;
import com.wizardingcraft.world.build.Mason;
import com.wizardingcraft.world.market.WickmarketPlan;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

/** The shape of the Skerry: a shallow sea, the islands that people live on, and bare stacks of rock around them. */
public final class SkerryTerrain {
    /** Everything the plans need stands on ground of this height. */
    static final int GROUND = SkerryRealm.ACADEMY.getY() - 1;
    /** Outside this distance there is only the open sea with its rocks. */
    private static final int HOME_WATERS = 300;
    private static final int CELL = 88;

    /** A rock in the sea near the academy. */
    private record Stack(int x, int z, double radius, int top) {
    }

    private static final Stack[] STACKS = {
            new Stack(-62, -40, 7.0, 84), new Stack(-78, -62, 5.0, 74), new Stack(58, -44, 8.0, 88), new Stack(74, -78, 5.5, 79), new Stack(-48, -128, 6.0, 78),
            new Stack(52, -138, 7.0, 82), new Stack(-34, -188, 9.0, 77), new Stack(38, -204, 6.0, 86), new Stack(-86, 122, 9.0, 92), new Stack(-52, 142, 6.0, 80),
            new Stack(46, 132, 9.0, 86), new Stack(78, 118, 6.0, 78), new Stack(4, 168, 11.0, 80), new Stack(158, -56, 7.0, 84), new Stack(196, -22, 6.0, 90)};

    @FunctionalInterface
    interface Visit {
        void at(int x, int z, double radius);
    }

    private SkerryTerrain() {
    }

    static void eachStack(Visit visit) {
        for (Stack stack : STACKS) {
            visit.at(stack.x, stack.z, stack.radius);
        }
    }

    /** The highest solid layer of a column. */
    public static int top(int x, int z) {
        double top = 40.0 + 4.0 * Mason.swell(x / 37.0, z / 37.0, 3) + 1.6 * Mason.swell(x / 11.0, z / 11.0, 8);
        if (Math.max(Math.abs(x), Math.abs(z)) < HOME_WATERS) {
            BlockPos academy = SkerryRealm.ACADEMY;
            BlockPos market = SkerryRealm.MARKET;
            top = Math.max(top, shore(RockPlan.edge(x - academy.getX(), z - academy.getZ()) - 9.0, 1.5, x, z));
            // The quay has walls, so the ground only has to come near them.
            top = Math.max(top, Math.min(SkerryRealm.SEA - 8, GROUND - 2.4 * WickmarketPlan.outside(x - market.getX(), z - market.getZ())));
            top = Math.max(top, shore(besideField(x, z), 1.15, x, z));
            top = Math.max(top, woods(x, z));
            for (Stack stack : STACKS) {
                top = Math.max(top, stack(stack, x, z));
            }
        } else {
            top = Math.max(top, farStack(x, z));
        }
        return MathHelper.floor(top);
    }

    /** The place for somebody's feet on open ground. */
    public static BlockPos landing(int x, int z) {
        return new BlockPos(x, top(x, z) + 1, z);
    }

    /** Level ground, and a beach that falls away ever more steeply. */
    private static double shore(double outside, double slope, int x, int z) {
        double ragged = outside + 2.4 * Mason.swell(x / 7.3, z / 7.3, 12) + 1.2 * Mason.swell(x / 3.1, z / 3.1, 17);
        return ragged <= 0.0 ? GROUND : GROUND - slope * Math.pow(ragged, 1.12);
    }

    /** How far a place is from the ground that the Galeball field takes. */
    private static double besideField(int x, int z) {
        BlockPos field = SkerryRealm.FIELD.center();
        double dx = Math.abs(x - field.getX()) - FieldPlan.REACH_ACROSS - 2.0;
        double dz = Math.abs(z - field.getZ()) - FieldPlan.REACH_ALONG - 2.0;
        double round = 16.0;
        double outside = Math.hypot(Math.max(0.0, dx + round), Math.max(0.0, dz + round)) - round;
        return Math.max(outside, Math.max(dx, dz) < -round ? -round : outside);
    }

    /** How far a place is from the edge of the Gnarlwood, negative inside. */
    static double besideWoods(double x, double z) {
        BlockPos woods = SkerryRealm.GNARLWOOD;
        return Math.hypot((x - woods.getX()) * 0.95, (z - woods.getZ()) * 0.86) - 47.0 + 6.0 * Mason.swell(x / 19.0, z / 19.0, 27);
    }

    /** Hills that rise to the west and end in cliffs. */
    private static double woods(int x, int z) {
        double outside = besideWoods(x, z) + 1.5 * Mason.swell(x / 4.1, z / 4.1, 23);
        double west = MathHelper.clamp((SkerryRealm.GNARLWOOD.getX() + 26.0 - x) / 40.0, 0.0, 1.0);
        double hills = GROUND + 2.0 + 7.0 * west + west * 3.4 * Mason.swell(x / 13.0, z / 13.0, 31) + 0.9 * Mason.swell(x / 6.0, z / 6.0, 37);
        return outside <= 0.0 ? hills : hills - 3.2 * outside;
    }

    private static double stack(Stack stack, int x, int z) {
        double away = Math.hypot(x - stack.x, z - stack.z);
        if (away > stack.radius + 24.0) {
            return 0.0;
        }
        double ragged = away - stack.radius + 1.7 * Mason.swell(x / 4.7, z / 4.7, 41) + 0.8 * Mason.swell(x / 2.2, z / 2.2, 44);
        if (ragged <= 0.0) {
            return stack.top + 1.6 * Mason.swell(x / 5.0, z / 5.0, 51) + Math.min(2.0, -ragged * 0.6);
        }
        // Upright above the water and a wide foot below.
        double fallen = stack.top - 6.5 * ragged;
        return Math.max(fallen, SkerryRealm.SEA + 1.0 - 1.4 * (ragged - (stack.top - SkerryRealm.SEA) / 6.5) - 1.0);
    }

    /** One rock in some of the squares of the open sea. */
    private static double farStack(int x, int z) {
        double top = 0.0;
        int cellX = Math.floorDiv(x, CELL);
        int cellZ = Math.floorDiv(z, CELL);
        int kind = Mason.speck(cellX * 5, 91, cellZ * 7);
        if (kind < 6) {
            int middleX = cellX * CELL + CELL / 2 + Mason.speck(cellX, 11, cellZ) - 8;
            int middleZ = cellZ * CELL + CELL / 2 + Mason.speck(cellX, 12, cellZ) - 8;
            top = stack(new Stack(middleX, middleZ, 4.0 + kind, 70 + 3 * Mason.speck(cellX, 13, cellZ) / 2), x, z);
        }
        return top;
    }
}
