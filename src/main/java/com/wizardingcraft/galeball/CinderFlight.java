package com.wizardingcraft.galeball;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** How the Cinder flies. The server, the arc that players aim with and the computer players all use the same sums. */
public final class CinderFlight {
    /** Blocks per tick lost to the ground in every tick, and what the air leaves of the speed. */
    public static final double GRAVITY = 0.028;
    public static final double DRAG = 0.985;
    /** How long it takes to wind up for the hardest throw. */
    public static final int FULL_CHARGE_TICKS = 24;

    private static final double SOFTEST = 0.55;
    private static final double HARDEST = 1.75;
    /** How much of the thrower's own speed the ball takes along. */
    private static final double CARRIED = 0.8;
    private static final double ARM = 0.7;
    private static final double BELOW_EYES = 0.25;

    private CinderFlight() {
    }

    /** The speed one tick later. The ball then moves by this much. */
    public static Vec3d step(Vec3d velocity) {
        return velocity.multiply(DRAG).add(0.0, -GRAVITY, 0.0);
    }

    /** @return how hard a throw is after winding up for so many ticks, from 0 to 1 */
    public static float powerAfter(float ticks) {
        float share = MathHelper.clamp(ticks / FULL_CHARGE_TICKS, 0.0F, 1.0F);
        return share * (2.0F - share);
    }

    /**
     * @param aim     where the thrower looks
     * @param carried how fast the thrower is moving
     */
    public static Vec3d launch(Vec3d aim, Vec3d carried, float power) {
        return aim.multiply(MathHelper.lerp(power, SOFTEST, HARDEST)).add(carried.multiply(CARRIED));
    }

    /** Where a throw starts. */
    public static Vec3d handOf(Vec3d eyes, Vec3d aim) {
        return eyes.add(aim.multiply(ARM)).add(0.0, -BELOW_EYES, 0.0);
    }

    /** The speed with which a ball has to leave to be at a certain place after so many ticks. */
    public static Vec3d speedToReach(Vec3d from, Vec3d to, int ticks) {
        double way = DRAG * (1.0 - Math.pow(DRAG, ticks)) / (1.0 - DRAG);
        double drop = GRAVITY / (1.0 - DRAG) * (ticks - way);
        return to.subtract(from).add(0.0, drop, 0.0).multiply(1.0 / way);
    }

    /** Where a ball will be after so many ticks if nothing gets in its way. */
    public static Vec3d placeAfter(Vec3d pos, Vec3d velocity, int ticks) {
        Vec3d at = pos;
        Vec3d speed = velocity;
        for (int i = 0; i < ticks; i++) {
            speed = step(speed);
            at = at.add(speed);
        }
        return at;
    }
}
