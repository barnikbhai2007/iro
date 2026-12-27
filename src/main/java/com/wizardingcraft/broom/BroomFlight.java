package com.wizardingcraft.broom;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * How a broom moves, one tick at a time. A pilot's own client, the server flying a computer player and the tests
 * all use the same sums.
 */
public final class BroomFlight {
    /** Blocks per tick gained in each tick, for a broom with an acceleration of 1. */
    private static final double THRUST = 0.05;
    private static final double BOOST_THRUST = 1.8;
    /** The last bit of speed comes slowly: this is the least share of the thrust that is left near the top. */
    private static final double LEAST_THRUST = 0.12;
    /** What a tick leaves of the speed without any throttle, with the brakes on, and above the top speed. */
    private static final double COAST = 0.978;
    private static final double BRAKE = 0.86;
    private static final double OVERSPEED = 0.955;
    private static final double STANDSTILL = 0.012;
    /** How much faster than on the level it is straight down, and how much slower straight up. */
    private static final double SLOPE = 0.12;
    /** The hover lift: how fast it rises in blocks per tick, and how quickly it gets there. */
    private static final double LIFT = 0.34;
    private static final double LIFT_GAIN = 0.2;
    /** Degrees per tick that a broom can turn at most, for a turn of 1. */
    private static final float FASTEST_TURN = 46.0F;
    /** Below this share of its top speed a coasting broom levels out. */
    private static final double LEVEL_BELOW = 0.25;

    /**
     * Where a broom is going.
     *
     * @param velocity blocks per tick
     * @param pitch    degrees, positive is nose down
     * @param yaw      degrees, not wrapped, so that it never jumps
     */
    public record Motion(Vec3d velocity, float pitch, float yaw) {
        public Vec3d heading() {
            return Vec3d.fromPolar(pitch, yaw);
        }
    }

    private BroomFlight() {
    }

    /**
     * Flies for one tick.
     *
     * @param control how much of the broom's grip on the air is left: 1 for all of it, less after a hard knock
     */
    public static Motion step(BroomKind kind, Motion now, BroomInput input, double control) {
        double top = kind.topStep();
        float turn = (float) (kind.turn() * control);
        float most = kind.turn() * FASTEST_TURN;
        float yaw = now.yaw() + MathHelper.clamp(MathHelper.wrapDegrees(input.yaw() - now.yaw()) * turn, -most, most);
        double level = input.throttle() > 0.0F ? 1.0 : Math.min(1.0, now.velocity().length() / (top * LEVEL_BELOW));
        float pitch = now.pitch() + MathHelper.clamp((float) (input.pitch() * level - now.pitch()) * turn, -most, most);

        Vec3d heading = Vec3d.fromPolar(pitch, yaw);
        double along = now.velocity().dotProduct(heading);
        Vec3d across = now.velocity().subtract(heading.multiply(along));
        Vec3d drift = across.multiply(1.0 - turn);
        if (input.ascend()) {
            drift = new Vec3d(drift.x, MathHelper.lerp(LIFT_GAIN, across.y, LIFT), drift.z);
        }
        double speed = nextSpeed(kind, along, topAt(kind, pitch, input), input);
        return new Motion(heading.multiply(speed).add(drift), pitch, yaw);
    }

    /** How fast the pilot wants to be, in blocks per tick. */
    private static double topAt(BroomKind kind, float pitch, BroomInput input) {
        double slope = 1.0 + SLOPE * MathHelper.sin(pitch * MathHelper.RADIANS_PER_DEGREE);
        return kind.topStep() * slope * input.throttle() * (input.boost() ? kind.boost() : 1.0);
    }

    private static double nextSpeed(BroomKind kind, double speed, double top, BroomInput input) {
        if (input.throttle() > 0.0F) {
            if (speed > top) {
                return Math.max(top, speed * OVERSPEED);
            }
            double left = MathHelper.clamp(2.0 * (1.0 - speed / top), LEAST_THRUST, 1.0);
            double thrust = THRUST * kind.acceleration() * (input.boost() ? BOOST_THRUST : 1.0);
            return Math.min(top, speed + thrust * left);
        }
        double slower = speed * (input.throttle() < 0.0F ? BRAKE : COAST);
        return Math.abs(slower) < STANDSTILL ? 0.0 : slower;
    }
}
