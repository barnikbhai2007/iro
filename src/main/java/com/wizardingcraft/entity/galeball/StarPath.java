package com.wizardingcraft.entity.galeball;

import net.minecraft.util.math.Vec3d;

import java.util.function.Supplier;

/**
 * A smooth curve that never ends. It runs through one point after another, and new ones are only thought up when they
 * are needed.
 */
public final class StarPath {
    /** Steps per tick that the curve is followed in, so that sharp bends are not cut. */
    private static final int STEPS = 4;
    private static final double SLOWEST = 0.75;

    private final Vec3d[] points = new Vec3d[4];
    private double share;

    /** Starts at a point, on the way in some direction. */
    public StarPath(Vec3d start, Vec3d heading, Supplier<Vec3d> next) {
        restart(start, heading, next);
    }

    /** Leaves the curve at this point and takes another way. */
    public void restart(Vec3d start, Vec3d heading, Supplier<Vec3d> next) {
        points[1] = start;
        points[2] = next.get();
        points[3] = next.get();
        double reach = points[2].distanceTo(start);
        // Seen from the point before the start, this is where it was heading.
        points[0] = heading.lengthSquared() < 1.0E-6 ? start.subtract(points[2].subtract(start)) : points[2].subtract(heading.normalize().multiply(2.0 * reach));
        share = 0.0;
    }

    /** Goes on along the curve by some blocks and says where that is. */
    public Vec3d advance(double blocks, Supplier<Vec3d> next) {
        double step = blocks / STEPS;
        for (int i = 0; i < STEPS; i++) {
            double forward = step / Math.max(SLOWEST, slope().length());
            double flown = place(share + forward).distanceTo(place(share));
            // Out of a tight bend the curve picks up speed, and it would jump ahead.
            share += flown > step ? forward * step / flown : forward;
            while (share >= 1.0) {
                share -= 1.0;
                points[0] = points[1];
                points[1] = points[2];
                points[2] = points[3];
                points[3] = next.get();
            }
        }
        return place(share);
    }

    private Vec3d place(double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return points[1].multiply(2.0)
                .add(points[2].subtract(points[0]).multiply(t))
                .add(points[0].multiply(2.0).subtract(points[1].multiply(5.0)).add(points[2].multiply(4.0)).subtract(points[3]).multiply(t2))
                .add(points[1].multiply(3.0).subtract(points[0]).subtract(points[2].multiply(3.0)).add(points[3]).multiply(t3))
                .multiply(0.5);
    }

    private Vec3d slope() {
        double t = share;
        return points[2].subtract(points[0])
                .add(points[0].multiply(2.0).subtract(points[1].multiply(5.0)).add(points[2].multiply(4.0)).subtract(points[3]).multiply(2.0 * t))
                .add(points[1].multiply(3.0).subtract(points[0]).subtract(points[2].multiply(3.0)).add(points[3]).multiply(3.0 * t * t))
                .multiply(0.5);
    }
}
