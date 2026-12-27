package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Lines for ribbons to follow. */
public final class Paths {
    private static final double TAU = Math.PI * 2.0;

    private Paths() {
    }

    /** A straight line that sways a little, more in the middle than at the ends. */
    public static Vec3d[] waver(Vec3d from, Vec3d to, double sway, float time) {
        double length = from.distanceTo(to);
        int points = MathHelper.clamp(MathHelper.ceil(length * 2.5), 4, 72);
        Basis around = Basis.facing(to.subtract(from));
        Vec3d[] path = new Vec3d[points + 1];
        for (int i = 0; i <= points; i++) {
            double t = (double) i / points;
            double along = t * length;
            double slack = Math.min(1.0, 5.0 * t) * Math.min(1.0, 5.0 * (1.0 - t));
            double reach = sway * slack * (0.65 + 0.35 * Math.sin(along * 1.9 - time * 0.55));
            path[i] = from.lerp(to, t).add(around.at(along * 0.8 - time * 0.3, reach));
        }
        return path;
    }

    /** A strand wound around a straight line, tightest where it starts. */
    public static Vec3d[] coil(Vec3d from, Vec3d to, double radius, double turnsPerBlock, double startAngle) {
        double length = from.distanceTo(to);
        int points = MathHelper.clamp(MathHelper.ceil(length * 7.0), 6, 220);
        Basis around = Basis.facing(to.subtract(from));
        Vec3d[] path = new Vec3d[points + 1];
        for (int i = 0; i <= points; i++) {
            double t = (double) i / points;
            double along = t * length;
            double opened = Math.min(1.0, along / 1.2);
            path[i] = from.lerp(to, t).add(around.at(startAngle + along * turnsPerBlock * TAU, radius * opened));
        }
        return path;
    }

    /** A point on the bend that leaves {@code from} towards {@code over} and arrives at {@code to}. */
    public static Vec3d bent(Vec3d from, Vec3d over, Vec3d to, double share) {
        double left = 1.0 - share;
        return from.multiply(left * left).add(over.multiply(2.0 * left * share)).add(to.multiply(share * share));
    }

    /** The same path, moved sideways as seen from the eye, so that it can run along the edge of a ribbon. */
    public static Vec3d[] beside(Vec3d[] path, Vec3d eye, double offset) {
        Vec3d[] moved = new Vec3d[path.length];
        for (int i = 0; i < path.length; i++) {
            Vec3d along = path[Math.min(i + 1, path.length - 1)].subtract(path[Math.max(i - 1, 0)]);
            Vec3d side = along.crossProduct(eye.subtract(path[i]));
            double length = side.length();
            moved[i] = length < 1.0E-7 ? path[i] : path[i].add(side.multiply(offset / length));
        }
        return moved;
    }

    /** A bolt of lightning: a line broken in the middle again and again, by less each time. */
    public static Vec3d[] jagged(Random random, Vec3d from, Vec3d to, double jag) {
        double length = from.distanceTo(to);
        int halvings = MathHelper.clamp(MathHelper.ceil(Math.log(Math.max(1.0, length / 0.32)) / Math.log(2.0)), 2, 6);
        int points = 1 << halvings;
        Basis around = Basis.facing(to.subtract(from));
        Vec3d[] path = new Vec3d[points + 1];
        path[0] = from;
        path[points] = to;
        double reach = length * jag;
        for (int step = points; step > 1; step /= 2) {
            for (int i = 0; i < points; i += step) {
                path[i + step / 2] = path[i].lerp(path[i + step], 0.5)
                        .add(around.at(random.nextDouble() * TAU, reach * (0.35 + 0.65 * random.nextDouble())));
            }
            reach *= 0.52;
        }
        return path;
    }
}
