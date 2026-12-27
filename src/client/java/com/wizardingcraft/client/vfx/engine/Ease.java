package com.wizardingcraft.client.vfx.engine;

import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;

/** Curves and colour mixes that effects share. All curves map 0 to 1 onto 0 to 1. */
public final class Ease {
    private static final float WHITE_TAKEN_OUT = 0.62F;

    private Ease() {
    }

    /** Fast at first, then settling. */
    public static float out(float t) {
        float left = 1.0F - clamp(t);
        return 1.0F - left * left * left;
    }

    /** Overshoots a little and springs back. */
    public static float outBack(float t) {
        float left = clamp(t) - 1.0F;
        return 1.0F + 2.4F * left * left * left + 1.4F * left * left;
    }

    /** How far x has got from low to high, with soft ends. */
    public static float smooth(float low, float high, float x) {
        float t = clamp((x - low) / (high - low));
        return t * t * (3.0F - 2.0F * t);
    }

    public static float clamp(float t) {
        return MathHelper.clamp(t, 0.0F, 1.0F);
    }

    /** Uneven shimmer around 1, for anything that burns. */
    public static float flicker(float time, float seed) {
        return 0.86F + 0.09F * MathHelper.sin(time * 1.7F + seed) + 0.05F * MathHelper.sin(time * 4.1F + seed * 2.3F);
    }

    public static int mix(int from, int to, float amount) {
        return ColorHelper.Argb.lerp(clamp(amount), from, to) & 0xFFFFFF;
    }

    /** The colour as it looks at its brightest: nearly white, with a hint of the original. */
    public static int hot(int rgb) {
        return mix(rgb, 0xFFFFFF, 0.72F);
    }

    /** The colour with most of the white taken out. Light adds up to white by itself, so pale spells need this to keep their colour. */
    public static int deep(int rgb) {
        int red = ColorHelper.Argb.getRed(rgb);
        int green = ColorHelper.Argb.getGreen(rgb);
        int blue = ColorHelper.Argb.getBlue(rgb);
        float white = WHITE_TAKEN_OUT * Math.min(red, Math.min(green, blue));
        float stretch = 255.0F / Math.max(1.0F, Math.max(red, Math.max(green, blue)) - white);
        return ColorHelper.Argb.getArgb(0, Math.round((red - white) * stretch), Math.round((green - white) * stretch), Math.round((blue - white) * stretch));
    }
}
