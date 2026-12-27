package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** Latchlift: three brass tumblers that click round until their notches line up, then spring apart. */
public final class UnlatchFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    /** When the latch gives, the same as on the server. */
    private static final int GIVES_AT = 6;
    private static final float CLICK_TICKS = 2.0F;
    private static final int SEGMENTS = 16;
    private static final double[] RADII = {0.42, 0.7, 1.0};
    /** Clicks each ring is away from its place at the start. */
    private static final int[] CLICKS = {-3, 2, -1};
    private static final double WIDTH = 0.2;
    private static final int SHADOW = 0x8A5A1E;

    public UnlatchFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (age != GIVES_AT) {
            return;
        }
        Vec3d outward = target().subtract(origin()).normalize();
        Basis plane = Basis.facing(outward);
        Look link = Look.of(Shape.LINK, Blend.BODY).colors(effect.primaryColor(), effect.primaryColor()).size(0.1, 0.08)
                .gravity(0.045F).bounces().life(18, 32).spin(0.3F);
        Look spark = Look.spark(effect.secondaryColor(), effect.primaryColor()).bounces();
        for (int i = FxStage.count(18); i > 0; i--) {
            Vec3d out = plane.at(FxStage.random().nextDouble() * TAU, 1.0);
            Vec3d from = origin().add(out.multiply(effect.intensity() * 0.7));
            (i % 3 == 0 ? link : spark).spawn(from, out.multiply(0.09).add(outward.multiply(0.08)).add(0.0, 0.05, 0.0));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        Vec3d middle = origin(canvas);
        Vec3d outward = target(canvas).subtract(middle).normalize();
        Basis plane = Basis.facing(outward);
        float given = Ease.clamp((t - GIVES_AT) / (effect.durationTicks() - GIVES_AT));
        float shown = Ease.smooth(0.0F, 2.0F, t) * (1.0F - Ease.smooth(0.35F, 1.0F, given));
        double size = effect.intensity() * (0.6 + 0.4 * Ease.outBack(t / 4.0F)) * (1.0 + 0.9 * Ease.out(given));
        int brass = effect.primaryColor();
        int pale = effect.secondaryColor();

        for (int ring = 0; ring < RADII.length; ring++) {
            double turn = Math.PI / 2.0 + turnOf(ring, t) + given * (ring % 2 == 0 ? 1.6 : -1.6);
            Vec3d at = middle.add(outward.multiply(0.03 + 0.05 * ring + 0.25 * ring * given));
            drawTumbler(canvas, at, plane, RADII[ring] * size, WIDTH * size, turn, ring % 2 == 0 ? brass : Ease.mix(brass, SHADOW, 0.3F), pale, shown);
        }
        float flash = t < GIVES_AT ? 0.25F * shown : 1.0F - Ease.smooth(0.0F, 0.5F, given);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, middle, size * 1.4, 0.0, brass, flash * 0.8F, 0.2);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, middle, size * 0.7, 0.4, pale, flash, 0.25);
    }

    /** Moves in clicks, with a pause after each one. */
    private static double turnOf(int ring, float t) {
        double click = Math.floor(t / CLICK_TICKS);
        double into = Ease.outBack((float) (t / CLICK_TICKS - click) * 1.5F);
        double clicks = Math.min(3.0, click + into) / 3.0;
        return CLICKS[ring] * (TAU / 8.0) * (1.0 - clicks);
    }

    /** A flat brass ring with a notch in it, which starts at the given angle. */
    private static void drawTumbler(FxCanvas canvas, Vec3d middle, Basis plane, double radius, double width, double turn, int rgb, int edgeRgb, float alpha) {
        for (int i = 1; i < SEGMENTS; i++) {
            double from = turn + TAU * (i - 0.5) / SEGMENTS;
            double to = turn + TAU * (i + 0.5) / SEGMENTS;
            // Every fourth piece is a tooth.
            double outer = i % 4 == 0 ? radius * 1.12 : radius;
            Vec3d innerFrom = middle.add(plane.at(from, radius - width));
            Vec3d innerTo = middle.add(plane.at(to, radius - width));
            Vec3d outerFrom = middle.add(plane.at(from, outer));
            Vec3d outerTo = middle.add(plane.at(to, outer));
            canvas.facet(Blend.BODY, innerFrom, innerTo, outerTo, outerFrom, i % 2 == 0 ? rgb : Ease.mix(rgb, edgeRgb, 0.25F), alpha);
            canvas.facet(Blend.GLOW, innerFrom, innerTo, outerTo, outerFrom, rgb, alpha * 0.25F);
            canvas.line(outerFrom, outerTo, 0.012, edgeRgb, alpha * 0.9F);
        }
    }
}
