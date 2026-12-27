package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** A ball of lamplight that floats, as it hangs over a full Glimjar and wherever one was poured out. */
public final class GoldenOrb {
    private static final int GOLD = 0xFFB52E;
    private static final int AMBER = 0xFF8A1E;
    private static final int PALE = 0xFFF3C4;
    private static final int MOTES = 5;

    private GoldenOrb() {
    }

    /** @param size its radius in blocks */
    public static void draw(FxCanvas canvas, Vec3d at, double size, double seed) {
        float t = canvas.time();
        double beat = 1.0 + 0.06 * Math.sin(t * 0.13 + seed);
        Vec3d axis = new Vec3d(0.3 * Math.sin(seed), 1.0, 0.3 * Math.cos(seed)).normalize();
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, size * 5.2 * beat, 0.0, AMBER, 0.5F);
        Solids.ball(canvas, Blend.BODY, at, axis, size * beat, t * 0.05 + seed, GOLD, 1.0F);
        Solids.ball(canvas, Blend.GLOW, at, axis, size * 1.04 * beat, t * 0.05 + seed, PALE, 0.5F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, size * 2.1, 0.0, PALE, 0.75F, size);
        for (int mote = 0; mote < MOTES; mote++) {
            double angle = t * 0.07 + mote * MathHelper.TAU / MOTES + seed;
            Vec3d beside = at.add(Math.cos(angle) * size * 2.0, Math.sin(angle * 2.0 + mote) * size * 0.9, Math.sin(angle) * size * 2.0);
            canvas.sprite(FxTexture.SHAPES, Blend.GLOW, Shape.SPARKLE.ordinal(), beside, size * 0.5, 0.0, PALE, 0.5F + 0.5F * MathHelper.sin(t * 0.3F + mote * 2.0F));
        }
    }
}
