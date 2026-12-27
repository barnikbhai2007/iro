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
    private final List<Tile> tiles;

    private GroundPatch(Vec3d center, List<Tile> tiles) {
        this.center = center;
        this.tiles = tiles;
    }

    /** @param reach how far above and below the centre to look for ground */
    public static GroundPatch find(ClientWorld world, Vec3d center, double radius, double reach) {
        List<Tile> tiles = new ArrayList<>();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int x = MathHelper.floor(center.x - radius); x <= MathHelper.floor(center.x + radius); x++) {
            for (int z = MathHelper.floor(center.z - radius); z <= MathHelper.floor(center.z + radius); z++) {
                double nearX = MathHelper.clamp(center.x, x, x + 1.0) - center.x;
                double nearZ = MathHelper.clamp(center.z, z, z + 1.0) - center.z;
                if (nearX * nearX + nearZ * nearZ <= radius * radius) {
                    double top = topOf(world, pos, x, z, center.y + reach, center.y - reach);
                    if (!Double.isNaN(top)) {
                        tiles.add(new Tile(x, z, top + LIFT));
                    }
                }
            }
        }
        return new GroundPatch(center, tiles);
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
        for (Tile tile : tiles) {
            if (tile.x == MathHelper.floor(spot.x) && tile.z == MathHelper.floor(spot.z)) {
                return new Vec3d(spot.x, tile.y, spot.z);
            }
        }
        return null;
    }

    List<Tile> tiles() {
        return tiles;
    }

    record Tile(int x, int z, double y) {
    }
}
