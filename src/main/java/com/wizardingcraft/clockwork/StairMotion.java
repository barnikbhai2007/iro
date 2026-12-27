package com.wizardingcraft.clockwork;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * The shape of the Clockwork Stair and the way it moves. Three flights of steps reach from the lamp shaft to the
 * galleries around it: the first climbs outwards to the first gallery, the second inwards to the landing around the shaft,
 * the third outwards again to the upper gallery. Every 20 seconds each of them swings on by a third of a turn.
 *
 * <p>All of it follows from the time alone, so every player and the server agree without a word. Places are counted from
 * the middle of the shaft's foot, with the front of the building towards falling z.
 */
public final class StairMotion {
    public static final int FLIGHTS = 3;
    /** Between the start of one swing and the start of the next. */
    public static final int CYCLE_TICKS = 400;
    public static final int SWING_TICKS = 70;
    /** The uppermost flight goes first. That way none of them comes close to another. */
    public static final int LAG_TICKS = 10;
    /** The time in a cycle at which the first flight begins to move. */
    public static final int STARTS_AT = CYCLE_TICKS - SWING_TICKS - (FLIGHTS - 1) * LAG_TICKS;

    public static final double INNER = 3.5;
    public static final double OUTER = 9.5;
    /** How high one flight climbs. */
    public static final double RISE = 6.0;
    public static final double HALF_WIDTH = 1.25;
    public static final int DOCKS = 3;

    private static final double DOCK_GAP = 360.0 / DOCKS;
    private static final double FLIGHT_GAP = 60.0;
    private static final double STEP = 0.6;
    private static final double RAIL_HEIGHT = 1.5;
    private static final double REST = 0.05;
    private static final double LEAP = 1.3;

    /** Where something is on a flight: outwards along it, across it, and how high the steps are there. */
    public record Spot(int flight, double out, double across, double floor) {
    }

    private StairMotion() {
    }

    /** How far through its swing a flight is, from 0 to 1. It stays at 0 while it rests. */
    public static double swing(int flight, double time) {
        double into = MathHelper.floorMod(time, CYCLE_TICKS) - STARTS_AT - (FLIGHTS - 1 - flight) * LAG_TICKS;
        double share = MathHelper.clamp(into / SWING_TICKS, 0.0, 1.0);
        return share * share * share * (share * (share * 6.0 - 15.0) + 10.0);
    }

    /** Where a flight points, in degrees: 0 is the front, 90 the side with rising x. */
    public static double bearing(int flight, double time) {
        double cycles = Math.floor(time / CYCLE_TICKS) % DOCKS;
        return MathHelper.floorMod(flight * FLIGHT_GAP + (cycles + swing(flight, time)) * DOCK_GAP, 360.0);
    }

    /** The height of the steps this far out. */
    public static double floor(int flight, double out) {
        double share = MathHelper.clamp((out - INNER) / (OUTER - INNER), 0.0, 1.0);
        return (flight + (climbsOutwards(flight) ? share : 1.0 - share)) * RISE;
    }

    public static boolean climbsOutwards(int flight) {
        return flight % 2 == 0;
    }

    /** The place of a point on a flight that points in some direction, whether or not it is within its edges. */
    public static Spot spot(int flight, double bearing, double x, double z) {
        double angle = Math.toRadians(bearing);
        double out = x * Math.sin(angle) - z * Math.cos(angle);
        double across = x * Math.cos(angle) + z * Math.sin(angle);
        return new Spot(flight, out, across, floor(flight, out));
    }

    private static boolean isOver(Spot spot, double slack) {
        return spot.out > INNER - 0.4 && spot.out < OUTER + 0.4 && Math.abs(spot.across) < HALF_WIDTH + slack;
    }

    /** The flight that carries somebody whose feet are here, or -1. Whoever jumps on it is still carried. */
    public static int carrier(double[] bearings, Vec3d feet, double slack) {
        for (int flight = 0; flight < FLIGHTS; flight++) {
            Spot spot = spot(flight, bearings[flight], feet.x, feet.z);
            if (isOver(spot, slack) && feet.y > spot.floor - REST - slack && feet.y < spot.floor + LEAP) {
                return flight;
            }
        }
        return -1;
    }

    /** Whether a flight's steps lie at most this far below a point. */
    public static boolean hasFloor(double[] bearings, Vec3d feet, double reach) {
        for (int flight = 0; flight < FLIGHTS; flight++) {
            Spot spot = spot(flight, bearings[flight], feet.x, feet.z);
            if (isOver(spot, 0.0) && feet.y >= spot.floor - REST && feet.y <= spot.floor + reach) {
                return true;
            }
        }
        return false;
    }

    /**
     * Keeps somebody on the steps and behind the railings.
     *
     * @param resting   which flights stand still. The railings of the galleries only sink where one of those ends
     * @param feet      where they are
     * @param step      where they want to go from there
     * @param halfWidth half of their width
     * @param railed    whether railings hold them. They do not hold someone who flies
     * @return the step they can take
     */
    public static Vec3d guide(double[] bearings, boolean[] resting, Vec3d feet, Vec3d step, double halfWidth, boolean railed) {
        double x = feet.x + step.x;
        double z = feet.z + step.z;
        int on = carrier(bearings, feet, 0.0);
        if (railed && on >= 0) {
            Spot next = spot(on, bearings[on], x, z);
            double side = Math.max(0.05, HALF_WIDTH - 0.12 - halfWidth);
            double across = next.out > INNER + 0.5 && next.out < OUTER - 0.2 ? MathHelper.clamp(next.across, -side, side) : next.across;
            double out = resting[on] ? next.out : Math.min(next.out, OUTER - halfWidth);
            double angle = Math.toRadians(bearings[on]);
            x = out * Math.sin(angle) + across * Math.cos(angle);
            z = -out * Math.cos(angle) + across * Math.sin(angle);
        } else if (railed) {
            double held = held(bearings, resting, feet, x, z, halfWidth);
            double distance = Math.hypot(x, z);
            if (held >= 0.0 && distance > 1.0E-4) {
                x *= held / distance;
                z *= held / distance;
            }
        }

        double y = step.y;
        for (int flight = 0; flight < FLIGHTS; flight++) {
            Spot next = spot(flight, bearings[flight], x, z);
            if (!isOver(next, 0.0) || feet.y < next.floor - STEP) {
                continue;
            }
            Spot now = spot(flight, bearings[flight], feet.x, feet.z);
            boolean stood = isOver(now, 0.0) && Math.abs(feet.y - now.floor) < REST;
            // Going down, the feet follow the steps instead of hopping from one to the next.
            if (feet.y + y < next.floor || stood && step.y <= 0.0 && next.floor > feet.y - STEP) {
                y = next.floor - feet.y;
            }
        }
        return new Vec3d(x - feet.x, y, z - feet.z);
    }

    /** The distance from the shaft at which a railing stops this step, or -1 if none is in the way. */
    private static double held(double[] bearings, boolean[] resting, Vec3d feet, double x, double z, double halfWidth) {
        double before = Math.hypot(feet.x, feet.z);
        double after = Math.hypot(x, z);
        for (int level = 1; level <= FLIGHTS; level++) {
            double height = level * RISE;
            if (feet.y < height - STEP || feet.y > height + RAIL_HEIGHT) {
                continue;
            }
            // The galleries lie outside their railing, the landing in the middle lies inside.
            boolean gallery = level % 2 == 1;
            double rail = gallery ? OUTER + 0.1 + halfWidth : INNER - 0.05 - halfWidth;
            boolean behind = gallery ? before >= rail - 0.1 && after < rail : before <= rail + 0.1 && after > rail;
            if (behind && !isGap(bearings, resting, level, x, z, halfWidth)) {
                return rail;
            }
        }
        return -1.0;
    }

    /** Whether a flight begins or ends at this level right here. */
    public static boolean isGap(double[] bearings, boolean[] resting, int level, double x, double z, double halfWidth) {
        for (int flight = level - 1; flight <= Math.min(level, FLIGHTS - 1); flight++) {
            Spot spot = spot(flight, bearings[flight], x, z);
            boolean still = level % 2 == 0 || resting[flight];
            if (still && spot.out > 0.0 && Math.abs(spot.across) <= HALF_WIDTH - halfWidth) {
                return true;
            }
        }
        return false;
    }
}
