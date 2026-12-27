package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.GroundPatch;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Ribbons of light that wind up around someone inside a soft column, over a turning circle. */
public final class HelixFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    private static final double HEIGHT = 2.5;
    private static final double TURNS = 1.9;
    private static final int STRANDS = 3;
    private static final int RIBBON_POINTS = 44;

    private GroundPatch ground;

    public HelixFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        ground = GroundPatch.find(world, origin(), effect.intensity() * 1.6 + 0.2, 1.2);
        Random random = FxStage.random();
        double radius = effect.intensity();
        Look mote = Look.of(Shape.SPARKLE, Blend.GLOW).colors(Ease.hot(effect.primaryColor()), effect.secondaryColor())
                .size(0.13, 0.03).gravity(-0.003F).drag(0.96F).life(16, 32).twinkles();
        Look haze = new Look(FxTexture.SMOKE, Blend.BODY).colors(effect.primaryColor(), effect.secondaryColor())
                .size(0.25, 0.7).alpha(0.3F).life(18, 30).gravity(-0.002F);
        for (int i = FxStage.count(3); i > 0; i--) {
            double angle = random.nextDouble() * TAU;
            Vec3d outward = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
            mote.spawn(origin().add(outward.multiply(radius * (0.5 + 0.6 * random.nextDouble()))).add(0.0, 0.1 + 1.5 * random.nextDouble(), 0.0),
                    new Vec3d(-outward.z * 0.03, 0.05 + 0.04 * random.nextDouble(), outward.x * 0.03));
            if (i == 1) {
                haze.spawn(origin().add(outward.multiply(radius)).add(0.0, 0.15, 0.0), new Vec3d(-outward.z * 0.04, 0.03, outward.x * 0.04));
            }
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        Vec3d base = origin(canvas);
        double radius = effect.intensity();
        int primary = effect.primaryColor();
        int secondary = effect.secondaryColor();
        int glow = Ease.deep(primary);
        int otherGlow = Ease.deep(secondary);
        float shown = presence(canvas, 3.0F, 7.0F);

        if (ground != null && !ground.isEmpty()) {
            double size = radius * 1.55 * Ease.outBack(t / 7.0F);
            canvas.decal(ground, FxTexture.CIRCLE_TIDE, Blend.BODY, size, t * 0.03, otherGlow, shown * 0.85F);
            canvas.decal(ground, FxTexture.CIRCLE_TIDE, Blend.GLOW, size, t * 0.03, otherGlow, shown * 0.35F);
            canvas.decal(ground, FxTexture.GLOW, Blend.GLOW, size * 1.1, 0.0, glow, shown * 0.6F);
        }
        // From the inside it would blind whoever it is meant for.
        Vec3d toEye = canvas.eye().subtract(base);
        float outside = Ease.smooth((float) radius * 0.7F, (float) radius * 1.8F, (float) toEye.horizontalLength());
        float strandsShown = shown * (0.3F + 0.7F * outside);

        Vec3d[] column = {base.add(0.0, HEIGHT * 1.25, 0.0), base};
        canvas.ribbon(FxTexture.SHAFT, Blend.BODY, column, radius * 1.15, Taper.NONE, primary, primary, shown * outside * 0.3F, 0.0, HEIGHT * 1.25);
        canvas.ribbon(FxTexture.SHAFT, Blend.GLOW, column, radius * 1.5, Taper.NONE, glow, otherGlow, shown * outside * 0.38F, 0.0, HEIGHT * 1.25);

        // A one-off climbs past the top and lets its tail follow. A lasting one simply keeps turning.
        double head = isLasting() ? 1.0 : 1.5 * Ease.smooth(0.0F, 1.0F, progress(canvas));
        double tail = isLasting() ? 0.0 : head - 0.6;
        for (int strand = 0; strand < STRANDS; strand++) {
            Vec3d[] path = new Vec3d[RIBBON_POINTS + 1];
            for (int i = 0; i <= RIBBON_POINTS; i++) {
                double climbed = Math.clamp(tail + (head - tail) * i / RIBBON_POINTS, 0.0, 1.0);
                double angle = climbed * TAU * TURNS + strand * TAU / STRANDS + t * 0.16;
                double reach = radius * (1.0 - 0.3 * climbed);
                path[i] = base.add(Math.cos(angle) * reach, 0.08 + climbed * HEIGHT, Math.sin(angle) * reach);
            }
            Taper taper = isLasting() ? Taper.ENDS : Taper.TAIL;
            // Every other strand has the second colour, so that both can be told apart.
            int own = strand % 2 == 0 ? glow : otherGlow;
            canvas.ribbon(FxTexture.STRAND, Blend.BODY, path, 0.17, taper, own, own, strandsShown * 0.95F, -t * 0.1, 1.2);
            canvas.ribbon(FxTexture.WISP, Blend.GLOW, path, 0.26, taper, own, own, strandsShown * 0.55F, -t * 0.12, 1.6);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, path, 0.06, taper, own, strand % 2 == 0 ? primary : secondary, strandsShown, -t * 0.2, 1.4);
            if (!isLasting() && head < 1.0) {
                canvas.sprite(FxTexture.FLARE, Blend.GLOW, path[RIBBON_POINTS], 0.42, t * 0.2, strand % 2 == 0 ? primary : secondary, shown);
                canvas.sprite(FxTexture.GLOW, Blend.GLOW, path[RIBBON_POINTS], 0.5, 0.0, own, shown * 0.7F);
            }
        }
    }
}
