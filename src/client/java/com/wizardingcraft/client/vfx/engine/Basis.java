package com.wizardingcraft.client.vfx.engine;

import net.minecraft.util.math.Vec3d;

/** Two unit vectors at right angles to a direction, for drawing things that face along it. */
public record Basis(Vec3d right, Vec3d up) {
    public static Basis facing(Vec3d direction) {
        Vec3d forward = direction.lengthSquared() < 1.0E-8 ? new Vec3d(0.0, 1.0, 0.0) : direction.normalize();
        Vec3d reference = Math.abs(forward.y) > 0.95 ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0);
        Vec3d right = forward.crossProduct(reference).normalize();
        return new Basis(right, right.crossProduct(forward));
    }

    public Vec3d at(double angle, double radius) {
        double x = Math.cos(angle) * radius;
        double y = Math.sin(angle) * radius;
        return new Vec3d(right.x * x + up.x * y, right.y * x + up.y * y, right.z * x + up.z * y);
    }
}
