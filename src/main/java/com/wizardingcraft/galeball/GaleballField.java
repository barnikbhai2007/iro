package com.wizardingcraft.galeball;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wizardingcraft.house.House;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Where everything on a Galeball field is. Places on it are given as blocks along the field, from one mast to the
 * other, blocks above the turf, and blocks across it, all counted from the middle.
 *
 * @param center the block above the turf in the very middle
 * @param axis   the way from one mast to the other
 */
public record GaleballField(BlockPos center, Direction.Axis axis) {
    /** From the middle to the white line: the turf is an oval of 96 by 56 blocks. */
    public static final double HALF_LENGTH = 48.0;
    public static final double HALF_WIDTH = 28.0;
    /** From the middle to each mast. */
    public static final int MAST = 42;
    /** From the turf to where the wind turns everybody back. */
    public static final double CEILING = 36.0;
    /** How far outside the white line balls and flyers may go. */
    public static final double MARGIN = 5.0;
    /** Where the stands are: along the field from the middle, and the row in front of them across the field. */
    public static final int STAND_ALONG = 19;
    public static final int STAND_ACROSS = 34;
    /** The rows of benches in a stand: the first is this high, and each one behind it is two blocks back and one up. */
    public static final int BENCH_ROWS = 4;
    public static final int FIRST_BENCH_HEIGHT = 8;
    public static final int FIRST_BENCH_BACK = 2;
    /** Benches reach from the aisle to here, on both sides of it. */
    public static final int BENCH_FROM = 2;
    public static final int BENCH_TO = 7;

    /** The two gateways in the middle of the long sides, and the bells that hang in them. */
    public static final int GATEWAY = 32;
    public static final int BELL_HEIGHT = 3;

    /** The bowls of fire around the field: how many, and how high they stand. */
    private static final int BEACONS = 16;
    public static final int BEACON_HEIGHT = 3;
    /** How hard the wind blows back whatever leaves the field, in blocks per tick gained in each tick. */
    private static final double WIND = 0.09;
    private static final double WALL_LENGTH = HALF_LENGTH + 4.4;
    private static final double WALL_WIDTH = HALF_WIDTH + 4.4;

    public static final Codec<GaleballField> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("center").forGetter(GaleballField::center),
            Direction.Axis.CODEC.fieldOf("axis").forGetter(GaleballField::axis)
    ).apply(instance, GaleballField::new));
    public static final PacketCodec<ByteBuf, GaleballField> PACKET_CODEC = PacketCodec.tuple(
            BlockPos.PACKET_CODEC, GaleballField::center,
            PacketCodecs.BOOL.xmap(alongX -> alongX ? Direction.Axis.X : Direction.Axis.Z, axis -> axis == Direction.Axis.X), GaleballField::axis,
            GaleballField::new);

    /** How the drawing of a field, which runs along x, is turned to lie like this one. */
    public BlockRotation turn() {
        return axis == Direction.Axis.X ? BlockRotation.NONE : BlockRotation.CLOCKWISE_90;
    }

    /** The place of a point of the drawing in the world. */
    public Vec3d at(double along, double up, double across) {
        double x = axis == Direction.Axis.X ? along : -across;
        double z = axis == Direction.Axis.X ? across : along;
        return new Vec3d(center.getX() + 0.5 + x, center.getY() + up, center.getZ() + 0.5 + z);
    }

    public BlockPos block(int along, int up, int across) {
        return new BlockPos(along, up, across).rotate(turn()).add(center);
    }

    /** A direction or speed of the drawing in the world. */
    public Vec3d way(double along, double up, double across) {
        return axis == Direction.Axis.X ? new Vec3d(along, up, across) : new Vec3d(-across, up, along);
    }

    /** The place of a point of the world on the field: x is along it, y above the turf, z across. */
    public Vec3d locate(Vec3d pos) {
        double x = pos.x - center.getX() - 0.5;
        double z = pos.z - center.getZ() - 0.5;
        return axis == Direction.Axis.X ? new Vec3d(x, pos.y - center.getY(), z) : new Vec3d(z, pos.y - center.getY(), -x);
    }

    /** From 0 in the middle to 1 on the white line, and more outside. */
    public double outwards(Vec3d pos) {
        Vec3d here = locate(pos);
        return Math.hypot(here.x / HALF_LENGTH, here.z / HALF_WIDTH);
    }

    /** Whether something is in the air over the field, or a little beside it. */
    public boolean contains(Vec3d pos) {
        Vec3d here = locate(pos);
        return here.y > -2.0 && here.y < CEILING
                && Math.hypot(here.x / (HALF_LENGTH + MARGIN), here.z / (HALF_WIDTH + MARGIN)) <= 1.0;
    }

    /** The wind around the field takes whatever flies out and brings it back. This is the speed it has then. */
    public Vec3d keepInside(Vec3d pos, Vec3d velocity) {
        Vec3d here = locate(pos);
        Vec3d kept = velocity;
        if (Math.hypot(here.x / (HALF_LENGTH + MARGIN), here.z / (HALF_WIDTH + MARGIN)) > 1.0) {
            Vec3d inwards = way(-here.x, 0.0, -here.z).normalize();
            double leaving = Math.max(0.0, -velocity.dotProduct(inwards));
            kept = kept.add(inwards.multiply(leaving * 0.4 + WIND));
        }
        if (here.y > CEILING) {
            kept = new Vec3d(kept.x, Math.min(kept.y, 0.1) - WIND, kept.z);
        }
        return kept;
    }

    /** The field with its stands and everything above it. */
    public Box surroundings() {
        Vec3d reach = way(HALF_LENGTH + 10.0, 0.0, STAND_ACROSS + 16.0);
        Vec3d middle = Vec3d.ofBottomCenter(center);
        return new Box(middle.subtract(reach.x, 6.0, reach.z), middle.add(reach.x, CEILING + 20.0, reach.z));
    }

    /** The three gates on the mast at one end: -1 or 1. */
    public List<Gate> gates(int end) {
        List<Gate> gates = new ArrayList<>();
        for (GateKind kind : GateKind.values()) {
            gates.add(new Gate(this, end, kind));
        }
        return gates;
    }

    public List<Gate> gates() {
        List<Gate> gates = gates(-1);
        gates.addAll(gates(1));
        return gates;
    }

    /** Blocks along and across the field to the middle of the front of a House's stand. */
    public static BlockPos standOf(House house) {
        return switch (house) {
            case KILN -> new BlockPos(-STAND_ALONG, 0, STAND_ACROSS);
            case BRIAR -> new BlockPos(STAND_ALONG, 0, STAND_ACROSS);
            case COMET -> new BlockPos(-STAND_ALONG, 0, -STAND_ACROSS);
            case TIDE -> new BlockPos(STAND_ALONG, 0, -STAND_ACROSS);
        };
    }

    /** A place in a House's stand: blocks to the side of its middle, above the ground, and behind its front row. */
    public Vec3d inStand(House house, double aside, double up, double back) {
        BlockPos stand = standOf(house);
        int outwards = Integer.signum(stand.getZ());
        return at(stand.getX() + aside, up, stand.getZ() + outwards * back);
    }

    /** Whether this is the place of one of the two bells in the gateways, which call everybody to a match. */
    public boolean isBell(BlockPos pos) {
        Vec3d here = locate(Vec3d.ofCenter(pos));
        return Math.abs(here.x) < 1.5 && Math.abs(here.y - BELL_HEIGHT) < 2.0 && Math.abs(Math.abs(here.z) - GATEWAY) < 2.0;
    }

    /** The bowls of fire on their posts, seen on the drawing. */
    public static List<BlockPos> drawnBeacons() {
        List<BlockPos> beacons = new ArrayList<>();
        for (int i = 0; i < BEACONS; i++) {
            double angle = (i + 0.5) * 2.0 * Math.PI / BEACONS;
            beacons.add(BlockPos.ofFloored(Math.cos(angle) * WALL_LENGTH + 0.5, BEACON_HEIGHT, Math.sin(angle) * WALL_WIDTH + 0.5));
        }
        return beacons;
    }

    /** Lights that nobody can see, which keep the field bright at night, seen on the drawing. */
    public static List<BlockPos> drawnLights() {
        List<BlockPos> lights = new ArrayList<>();
        scatterLights(lights, 7, 2, 0.93);
        scatterLights(lights, 12, 13, 0.98);
        return lights;
    }

    private static void scatterLights(List<BlockPos> lights, int gap, int height, double within) {
        int steps = (int) (HALF_LENGTH / gap) + 1;
        for (int i = -steps; i <= steps; i++) {
            for (int j = -steps; j <= steps; j++) {
                if (Math.hypot(i * gap / HALF_LENGTH, j * gap / HALF_WIDTH) <= within) {
                    lights.add(new BlockPos(i * gap, height, j * gap));
                }
            }
        }
    }

    /** Turns a place on the drawing into a place in the world. */
    public BlockPos place(BlockPos drawn) {
        return drawn.rotate(turn()).add(center);
    }
}
