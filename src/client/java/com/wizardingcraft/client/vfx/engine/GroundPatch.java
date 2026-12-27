package com.wizardingcraft.client.vfx.engine;

import net.minecraft.block.BlockState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The tops of the blocks around a spot, so that a flat picture can be laid over uneven ground. */
public final class GroundPatch {
    /** Keeps the picture from flickering against the block below it. */
    private static final double LIFT = 0.018;

    private final Vec3d center;
    private final int fromX;
    private final int fromZ;
    private final int sizeX;
    private final int sizeZ;
    /** Height of the ground for every column of the square around the centre. Not a number where there is none. */
    private final double[] tops;
    private final List<Tile> tiles = new ArrayList<>();

    private GroundPatch(Vec3d center, double radius) {
        this.center = center;
        this.fromX = MathHelper.floor(center.x - radius);
        this.fromZ = MathHelper.floor(center.z - radius);
        this.sizeX = MathHelper.floor(center.x + radius) - fromX + 1;
        this.sizeZ = MathHelper.floor(center.z + radius) - fromZ + 1;
        this.tops = new double[sizeX * sizeZ];
    }

    /** @param reach how far above and below the centre to look for ground */
    public static GroundPatch find(ClientWorld world, Vec3d center, double radius, double reach) {
        GroundPatch patch = new GroundPatch(center, radius);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int i = 0; i < patch.tops.length; i++) {
            int x = patch.fromX + i % patch.sizeX;
            int z = patch.fromZ + i / patch.sizeX;
            double nearX = MathHelper.clamp(center.x, x, x + 1.0) - center.x;
            double nearZ = MathHelper.clamp(center.z, z, z + 1.0) - center.z;
            patch.tops[i] = nearX * nearX + nearZ * nearZ > radius * radius
                    ? Double.NaN
                    : topOf(world, pos, x, z, center.y + reach, center.y - reach) + LIFT;
            if (!Double.isNaN(patch.tops[i])) {
                patch.tiles.add(new Tile(x, z, patch.tops[i]));
            }
        }
        return patch;
    }

    private static double topOf(ClientWorld world, BlockPos.Mutable pos, int x, int z, double highest, double lowest) {
        for (int y = MathHelper.floor(highest); y >= MathHelper.floor(lowest); y--) {
            BlockState state = world.getBlockState(pos.set(x, y, z));
            VoxelShape shape = state.getCollisionShape(world, pos);
            double height = shape.isEmpty() ? state.getFluidState().getHeight(world, pos) : shape.getMax(Direction.Axis.Y);
            if (height > 0.0) {
                double top = y + height;
                return top > highest ? Double.NaN : top;
            }
        }
        return Double.NaN;
    }

    public boolean isEmpty() {
        return tiles.isEmpty();
    }

    public Vec3d center() {
        return center;
    }

    /** The same spot on top of the ground, or null if there is none there. */
    public @Nullable Vec3d settle(Vec3d spot) {
        int x = MathHelper.floor(spot.x) - fromX;
        int z = MathHelper.floor(spot.z) - fromZ;
        double top = x < 0 || z < 0 || x >= sizeX || z >= sizeZ ? Double.NaN : tops[z * sizeX + x];
        return Double.isNaN(top) ? null : new Vec3d(spot.x, top, spot.z);
    }

    List<Tile> tiles() {
        return tiles;
    }

    record Tile(int x, int z, double y) {
    }
}
