package com.wizardingcraft.galeball.ai;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomInput;
import com.wizardingcraft.galeball.GaleballField;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Turns "fly there" into what a pilot does with a broom. */
public final class Steering {
    /** From the bottom of a broom to the middle of its rider. */
    private static final double RIDER = 1.05;
    private static final float STEEPEST = 62.0F;
    /** Below this height nobody flies unless they have to. */
    private static final double LOWEST = 1.2;
    private static final double MAST_WIDTH = 3.6;

    private Steering() {
    }

    /** The yaw that faces a certain way, in degrees. */
    public static float yawOf(Vec3d way) {
        return (float) (MathHelper.atan2(-way.x, way.z) * MathHelper.DEGREES_PER_RADIAN);
    }

    /** The pitch that faces a certain way, in degrees. Positive is down. */
    public static float pitchOf(Vec3d way) {
        return (float) (-MathHelper.atan2(way.y, way.horizontalLength()) * MathHelper.DEGREES_PER_RADIAN);
    }

    /** Where a rider's middle is. That is what has to get somewhere. */
    static Vec3d riderOf(BroomEntity broom) {
        return broom.getPos().add(0.0, RIDER, 0.0);
    }

    /**
     * Flies to a place and on beyond it.
     *
     * @param speed blocks per tick
     */
    static BroomInput race(GaleballField field, BroomEntity broom, Vec3d goal, double speed) {
        Vec3d here = riderOf(broom);
        Vec3d way = aroundMasts(field, here, goal).subtract(here);
        if (way.lengthSquared() < 1.0E-4) {
            return new BroomInput(0.0F, broom.getYaw(), -1.0F, false, false);
        }
        double now = broom.getVelocity().length();
        double top = broom.kind().topStep();
        boolean boosts = speed > top;
        double facing = Vec3d.fromPolar(broom.getPitch(), broom.getYaw()).dotProduct(way.normalize());
        float throttle;
        if (facing < 0.25) {
            // First it has to turn round, and it does that best when it is slow.
            throttle = now > 0.45 ? -1.0F : 0.3F;
        } else if (now > speed * 1.3 + 0.06) {
            throttle = -1.0F;
        } else {
            throttle = (float) MathHelper.clamp(speed / (boosts ? top * broom.kind().boost() : top), 0.08, 1.0);
        }
        boolean climbs = way.y > 1.5 && way.y > way.horizontalLength() * 0.8;
        return new BroomInput(MathHelper.clamp(pitchOf(way), -STEEPEST, STEEPEST), yawOf(way), throttle, climbs, boosts);
    }

    /**
     * Glides to a place in any direction, stops there, and keeps facing something all the while.
     *
     * @param speed at most so many blocks per tick
     */
    static BroomInput hover(BroomEntity broom, Vec3d place, Vec3d look, double speed) {
        Vec3d here = riderOf(broom);
        Vec3d way = place.subtract(here);
        double distance = way.length();
        Vec3d wish = distance < 0.05 ? Vec3d.ZERO : way.multiply(Math.min(speed, distance * 0.2) / distance);
        broom.setVelocity(broom.getVelocity().lerp(wish.multiply(1.6), 0.4));
        Vec3d view = look.subtract(here);
        return new BroomInput(MathHelper.clamp(pitchOf(view) * 0.4F, -20.0F, 20.0F), yawOf(view), 0.0F, false, false);
    }

    /** Keeps a goal over the field and off the ground. */
    static Vec3d within(GaleballField field, Vec3d goal) {
        Vec3d drawn = field.locate(goal);
        double out = Math.hypot(drawn.x / GaleballField.HALF_LENGTH, drawn.z / GaleballField.HALF_WIDTH);
        double pull = out > 0.97 ? 0.97 / out : 1.0;
        return field.at(drawn.x * pull, MathHelper.clamp(drawn.y, LOWEST, GaleballField.CEILING - 5.0), drawn.z * pull);
    }

    /** A place to fly to first if one of the masts stands in the way. */
    private static Vec3d aroundMasts(GaleballField field, Vec3d from, Vec3d to) {
        Vec3d start = field.locate(from);
        Vec3d end = field.locate(to);
        double dx = end.x - start.x;
        double dz = end.z - start.z;
        double length = dx * dx + dz * dz;
        if (length < 1.0) {
            return to;
        }
        for (int side = -1; side <= 1; side += 2) {
            double mast = side * GaleballField.MAST;
            double share = ((mast - start.x) * dx - start.z * dz) / length;
            if (share <= 0.02 || share >= 0.98) {
                continue;
            }
            double nearX = start.x + dx * share - mast;
            double nearZ = start.z + dz * share;
            if (nearX * nearX + nearZ * nearZ < MAST_WIDTH * MAST_WIDTH) {
                double aside = Math.signum(nearZ == 0.0 ? 1.0 : nearZ) * (MAST_WIDTH + 1.5);
                return field.at(mast - side * 1.5, MathHelper.lerp(share, start.y, end.y), aside);
            }
        }
        return to;
    }
}
