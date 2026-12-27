package com.wizardingcraft.world.academy;

import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Mason;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.MathHelper;

/** The sea stack that carries the academy: flat where something is built on it, steep and overgrown at the edges. */
public final class RockPlan {
    private static final double APRON = 1.0;
    private static final double CLIFF = 8.0;
    private static final int WEST = -54;
    private static final int EAST = 54;
    private static final int NORTH = -38;
    private static final int SOUTH = 116;

    private RockPlan() {
    }

    static void draw(Blueprint plan) {
        for (int x = WEST; x <= EAST; x++) {
            for (int z = NORTH; z <= SOUTH; z++) {
                int height = height(x, z);
                if (height <= 0) {
                    continue;
                }
                for (int y = 0; y < height - 1; y++) {
                    plan.set(x, y, z, stone(x, y, z));
                }
                plan.set(x, height - 1, z, soil(x, z, height));
                plan.footing(x, -1, z, Blocks.STONE.getDefaultState());
                if (edge(x, z) > 0.0) {
                    plant(plan, x, height, z);
                }
            }
        }
    }

    /** How many layers of rock lie above the ground here. */
    public static int height(int x, int z) {
        double edge = edge(x, z);
        if (edge <= APRON) {
            return AcademyPlan.FLOOR;
        }
        double slope = (edge - APRON) / CLIFF + 0.24 * Mason.swell(x / 4.5, z / 4.5, 5) + 0.1 * Mason.swell(x / 2.1, z / 2.1, 9);
        return MathHelper.clamp((int) Math.round(AcademyPlan.FLOOR * (1.0 - Math.pow(Math.max(0.0, slope), 1.4))), 0, AcademyPlan.FLOOR);
    }

    /** How far a column is from the ground that the buildings need, in blocks. Negative on it. */
    public static double edge(double x, double z) {
        double edge = box(x, z, -22, -27, 22, 0);
        edge = Math.min(edge, box(x, z, -17, -4, 17, 52));
        edge = Math.min(edge, round(x, z, 0, 57, 17));
        edge = Math.min(edge, round(x, z, -30, 57, 12));
        edge = Math.min(edge, box(x, z, -30, 50, 0, 64));
        edge = Math.min(edge, box(x, z, 14, 0, 32, 48));
        edge = Math.min(edge, round(x, z, 32, 57, 11));
        edge = Math.min(edge, box(x, z, 0, 48, 32, 66));
        return Math.min(edge, box(x, z, -12, 57, 12, 103));
    }

    private static double box(double x, double z, double west, double north, double east, double south) {
        double dx = Math.max(west - x, x - east);
        double dz = Math.max(north - z, z - south);
        return dx > 0.0 && dz > 0.0 ? Math.hypot(dx, dz) : Math.max(dx, dz);
    }

    private static double round(double x, double z, double middleX, double middleZ, double radius) {
        return Math.hypot(x - middleX, z - middleZ) - radius;
    }

    /** Darker below, where the waves reach. */
    static Block stone(int x, int y, int z) {
        int speck = Mason.speck(x / 2, y, z / 2);
        if (y <= 1) {
            return speck < 5 ? Blocks.MOSSY_COBBLESTONE : speck < 10 ? Blocks.TUFF : Blocks.ANDESITE;
        }
        return speck < 6 ? Blocks.ANDESITE : speck < 8 ? Blocks.COBBLESTONE : Blocks.STONE;
    }

    private static Block soil(int x, int z, int height) {
        double patch = Mason.swell(x / 6.0, z / 6.0, 21);
        return height > 2 && patch > 0.45 ? Blocks.MOSS_BLOCK : height < AcademyPlan.FLOOR && Mason.speck(x, height, z) < 4 ? Blocks.STONE : Blocks.GRASS_BLOCK;
    }

    static void plant(Blueprint plan, int x, int y, int z) {
        Block soil = plan.at(x, y - 1, z) == null ? Blocks.AIR : plan.at(x, y - 1, z).getBlock();
        if (soil != Blocks.GRASS_BLOCK && soil != Blocks.MOSS_BLOCK) {
            return;
        }
        int speck = Mason.speck(x, y + 7, z);
        if (Mason.swell(x / 5.0, z / 5.0, 33) > 0.15 && speck < 9) {
            plan.set(x, y, z, ModBlocks.HEATHER);
        } else if (speck < 4) {
            plan.set(x, y, z, Blocks.SHORT_GRASS);
        } else if (speck == 4) {
            plan.set(x, y, z, Blocks.OXEYE_DAISY);
        }
    }
}
