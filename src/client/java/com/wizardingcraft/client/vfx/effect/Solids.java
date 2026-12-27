package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import net.minecraft.util.math.Vec3d;

/** Simple solid shapes with flat sides, for magic that has a body. */
public final class Solids {
    /** Pairs of radius and height from pole to pole. */
    private static final double[][] BALL = {{0.0, -1.0}, {0.707, -0.707}, {1.0, 0.0}, {0.707, 0.707}, {0.0, 1.0}};

    private Solids() {
    }

    /**
     * A shape turned on a lathe.
     *
     * @param foot    where its axis starts
     * @param axis    unit vector it stands along
     * @param profile pairs of radius and height, from one end to the other
     */
    public static void lathe(FxCanvas canvas, Blend blend, Vec3d foot, Vec3d axis, double[][] profile, double size, int sides, double turn,
                      int rgb, float alpha) {
        Basis around = Basis.facing(axis);
        for (int level = 1; level < profile.length; level++) {
            Vec3d low = foot.add(axis.multiply(profile[level - 1][1] * size));
            Vec3d high = foot.add(axis.multiply(profile[level][1] * size));
            double lowRadius = profile[level - 1][0] * size;
            double highRadius = profile[level][0] * size;
            for (int side = 0; side < sides; side++) {
                double from = turn + Math.PI * 2.0 * side / sides;
                double to = turn + Math.PI * 2.0 * (side + 1) / sides;
                canvas.facet(blend, low.add(around.at(from, lowRadius)), low.add(around.at(to, lowRadius)),
                        high.add(around.at(to, highRadius)), high.add(around.at(from, highRadius)), rgb, alpha);
            }
        }
    }

    /**
     * A ring of flat plates standing round an axis, with glowing runes on the outside.
     *
     * @param share how much of the ring is there, 0 to 1. The rest is missing plates.
     */
    public static void runeBand(FxCanvas canvas, Vec3d middle, Vec3d axis, double radius, double halfHeight, int sides, double turn, float share,
                         int plateRgb, float plateAlpha, int runeRgb, float runeAlpha) {
        Basis around = Basis.facing(axis);
        Vec3d half = axis.multiply(halfHeight);
        // The strip of runes is six times as long as it is high.
        double repeats = Math.max(1.0, Math.round(radius * Math.PI * 2.0 / (halfHeight * 2.0) / 6.0));
        int plates = Math.round(sides * share);
        for (int side = 0; side < plates; side++) {
            Vec3d a = around.at(turn + Math.PI * 2.0 * side / sides, radius);
            Vec3d b = around.at(turn + Math.PI * 2.0 * (side + 1) / sides, radius);
            Vec3d low = middle.subtract(half);
            Vec3d high = middle.add(half);
            canvas.facet(Blend.BODY, low.add(a), low.add(b), high.add(b), high.add(a), plateRgb, plateAlpha);
            // Glows have no depth, so runes on the far side would shine through the plates in front.
            boolean near = a.add(b).dotProduct(canvas.eye().subtract(middle)) > radius * radius * 2.0;
            float glow = near ? runeAlpha : runeAlpha * 0.2F;
            float from = (float) (repeats * side / sides);
            float to = (float) (repeats * (side + 1) / sides);
            canvas.vertex(FxTexture.RUNES, Blend.GLOW, high.add(a.multiply(1.02)), from, 0.0F, runeRgb, glow);
            canvas.vertex(FxTexture.RUNES, Blend.GLOW, low.add(a.multiply(1.02)), from, 1.0F, runeRgb, glow);
            canvas.vertex(FxTexture.RUNES, Blend.GLOW, low.add(b.multiply(1.02)), to, 1.0F, runeRgb, glow);
            canvas.vertex(FxTexture.RUNES, Blend.GLOW, high.add(b.multiply(1.02)), to, 0.0F, runeRgb, glow);
        }
    }

    /** A ball with flat sides, turned around the given axis. */
    public static void ball(FxCanvas canvas, Blend blend, Vec3d middle, Vec3d axis, double radius, double turn, int rgb, float alpha) {
        lathe(canvas, blend, middle, axis, BALL, radius, 8, turn, rgb, alpha);
    }

    /** A box given by its middle and by the ways from there to its right, upper and front side. */
    public static void box(FxCanvas canvas, Blend blend, Vec3d middle, Vec3d right, Vec3d up, Vec3d front, int rgb, float alpha) {
        side(canvas, blend, middle.add(right), up, front, rgb, alpha);
        side(canvas, blend, middle.subtract(right), up, front, rgb, alpha);
        side(canvas, blend, middle.add(up), front, right, rgb, alpha);
        side(canvas, blend, middle.subtract(up), front, right, rgb, alpha);
        side(canvas, blend, middle.add(front), right, up, rgb, alpha);
        side(canvas, blend, middle.subtract(front), right, up, rgb, alpha);
    }

    private static void side(FxCanvas canvas, Blend blend, Vec3d middle, Vec3d a, Vec3d b, int rgb, float alpha) {
        canvas.facet(blend, middle.add(a).add(b), middle.add(a).subtract(b), middle.subtract(a).subtract(b), middle.subtract(a).add(b), rgb, alpha);
    }

    /** A crystal: two pyramids base to base. Longer along its axis than across. */
    public static void crystal(FxCanvas canvas, Blend blend, Vec3d middle, Vec3d axis, double length, double width, double turn, int rgb, float alpha) {
        lathe(canvas, blend, middle.subtract(axis.multiply(length)), axis, new double[][] {{0.0, 0.0}, {width, length * 0.7}, {0.0, length * 2.0}},
                1.0, 4, turn, rgb, alpha);
    }
}
