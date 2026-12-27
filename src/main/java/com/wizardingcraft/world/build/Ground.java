package com.wizardingcraft.world.build;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Finds out how a building fits onto the land. */
public final class Ground {
    private static final int SAMPLE_GAP = 8;

    private Ground() {
    }

    /** How to turn a plan so that its back points in the given direction. */
    public static BlockRotation turnTowards(Direction back) {
        return switch (back) {
            case WEST -> BlockRotation.CLOCKWISE_90;
            case NORTH -> BlockRotation.CLOCKWISE_180;
            case EAST -> BlockRotation.COUNTERCLOCKWISE_90;
            default -> BlockRotation.NONE;
        };
    }

    /** Where somebody looks in a turned plan who looks along {@code yaw} in the drawn one. */
    public static float yaw(float yaw, BlockRotation turn) {
        return yaw + 90.0F * turn.ordinal();
    }

    /**
     * The height that most of the ground has, so that as little as possible has to be dug up or filled in.
     *
     * @param half  how far the plan reaches to the left and to the right of its middle
     * @param front the plan's first row
     * @param back  the plan's last row
     */
    public static int level(ServerWorld world, BlockPos middle, BlockRotation turn, int half, int front, int back) {
        List<Integer> heights = new ArrayList<>();
        for (int x = -half; x <= half; x += SAMPLE_GAP) {
            for (int z = front; z <= back; z += SAMPLE_GAP) {
                BlockPos spot = new BlockPos(x, 0, z).rotate(turn).add(middle);
                world.getChunk(spot);
                heights.add(world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, spot.getX(), spot.getZ()));
            }
        }
        Collections.sort(heights);
        return heights.get(heights.size() / 2);
    }
}
