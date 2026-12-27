package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** Fairwind Cordial: golden ribbons that keep winding up around somebody, with sparks between them. */
public final class AuraFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    private static final int STRANDS = 4;
    private static final int POINTS = 20;
    private static final double RADIUS = 0.66;
    /** How much of the way up one ribbon covers. */
    private static final double LENGTH = 0.7;

    public AuraFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        double angle = FxStage.random().nextDouble() * TAU;
        double out = 0.35 + 0.4 * FxStage.random().nextDouble();
        if (age % 2 == 0) {
            Look.of(age % 6 == 0 ? Shape.STAR : Shape.SPARKLE, Blend.GLOW).colors(effect.secondaryColor(), Ease.deep(effect.primaryColor())).size(0.1, 0.02).life(18, 30)
                    .gravity(-0.001F).drag(0.97F).twinkles()
                    .spawn(origin().add(Math.cos(angle) * out, effect.intensity() * 0.8 * FxStage.random().nextDouble(), Math.sin(angle) * out), new Vec3d(0.0, 0.03, 0.0));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float shown = presence(canvas, 8.0F, 10.0F);
        Vec3d feet = origin(canvas);
        double tall = effect.intensity() * 1.05;
        // From the inside only what is low and far out is drawn at full strength.
        float outside = 0.18F + 0.82F * Ease.smooth(0.5F, 1.5F, (float) canvas.eye().subtract(feet).horizontalLength());
        int gold = effect.primaryColor();
        int deep = Ease.deep(gold);
        for (int strand = 0; strand < STRANDS; strand++) {
            double start = (t * 0.017 + (double) strand / STRANDS) % 1.0 * (1.0 + LENGTH) - LENGTH;
            Vec3d[] path = new Vec3d[POINTS + 1];
            for (int i = 0; i <= POINTS; i++) {
                double climbed = Math.clamp(start + LENGTH * i / POINTS, 0.0, 1.0);
                double angle = climbed * TAU * 1.15 + strand * TAU / STRANDS + t * 0.05;
                double reach = RADIUS * (1.0 - 0.25 * climbed);
                path[i] = feet.add(Math.cos(angle) * reach, 0.05 + climbed * tall, Math.sin(angle) * reach);
            }
            canvas.ribbon(FxTexture.STRAND, Blend.BODY, path, 0.095, Taper.ENDS, gold, effect.secondaryColor(), shown * outside * 0.9F, 0.0, 1.2);
            canvas.ribbon(FxTexture.WISP, Blend.GLOW, path, 0.26, Taper.ENDS, deep, deep, shown * outside, -t * 0.05, 1.4);
        }
        Basis flat = Basis.facing(new Vec3d(0.0, 1.0, 0.0));
        canvas.hoop(Blend.GLOW, feet.add(0.0, 0.07, 0.0), flat, RADIUS * (1.0 + 0.05 * Math.sin(t * 0.15)), 0.16, deep, shown * 0.8F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, feet.add(0.0, tall * 0.5, 0.0), tall * 0.95, 0.0, deep, shown * outside * 0.5F);
    }
}
