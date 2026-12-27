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
import net.minecraft.util.math.random.Random;

/** A goal. The opening of the gate flares up like a skin of light that breaks, and rings run outwards from its rim. */
public final class RippleFx extends SpellFx {
    private static final int RINGS = 4;
    private static final float RING_EVERY = 4.0F;
    private static final float RING_LASTS = 17.0F;
    private static final double RING_GROWS = 2.1;
    private static final double RING_FLIES = 2.4;

    public RippleFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (age > 3) {
            return;
        }
        Vec3d middle = origin();
        Vec3d way = target().subtract(middle).normalize();
        Basis plane = Basis.facing(way);
        double radius = effect.intensity();
        Random random = FxStage.random();
        for (int i = FxStage.count(26.0); i > 0; i--) {
            Vec3d out = plane.at(random.nextDouble() * Math.PI * 2.0, 1.0);
            Look.spark(0xFFFFFF, effect.primaryColor()).size(0.09, 0.03).life(14, 30).stretch(3.0F)
                    .spawn(middle.add(out.multiply(radius)), out.multiply(0.12 + 0.3 * random.nextDouble()).add(way.multiply(0.35 * random.nextDouble())));
        }
        if (age == 0) {
            Look star = Look.of(Shape.STAR, Blend.BODY).colors(0xFFFFFF, effect.secondaryColor()).size(0.24, 0.1).gravity(0.008F).drag(0.93F).life(24, 44).lingers();
            for (int i = FxStage.count(22.0); i > 0; i--) {
                Vec3d out = plane.at(random.nextDouble() * Math.PI * 2.0, radius * Math.sqrt(random.nextDouble()));
                star.spawn(middle.add(out), way.multiply(0.1 + 0.4 * random.nextDouble()).add(out.multiply(0.06)).add(0.0, 0.05, 0.0));
            }
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        Vec3d middle = origin(canvas);
        Vec3d way = target(canvas).subtract(middle).normalize();
        Basis plane = Basis.facing(way);
        double radius = effect.intensity();
        float t = age(canvas);
        int color = effect.primaryColor();
        int light = effect.secondaryColor();

        float skin = 1.0F - Ease.smooth(2.0F, 20.0F, t);
        if (skin > 0.0F) {
            // It bulges out behind the ball before it is gone.
            Vec3d bulge = middle.add(way.multiply(0.7 * Ease.out(t / 10.0F)));
            canvas.disc(FxTexture.CAUSTICS, Blend.BODY, bulge, way, radius, t * 0.06, light, skin * 0.85F);
            canvas.disc(FxTexture.CAUSTICS, Blend.GLOW, bulge, way, radius * 1.04, -t * 0.05, Ease.deep(color), skin);
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, middle, radius * 2.4, 0.0, Ease.deep(color), skin * 0.7F);
        }
        float flash = 1.0F - Ease.clamp(t / 5.0F);
        if (flash > 0.0F) {
            canvas.sprite(FxTexture.FLARE, Blend.GLOW, middle, radius * 2.0 * (1.5 - flash), 0.4, Ease.hot(light), flash);
        }
        for (int ring = 0; ring < RINGS; ring++) {
            float share = (t - ring * RING_EVERY) / RING_LASTS;
            if (share <= 0.0F || share >= 1.0F) {
                continue;
            }
            float grown = Ease.out(share);
            float left = (1.0F - share) * (1.0F - 0.15F * ring);
            Vec3d at = middle.add(way.multiply(RING_FLIES * grown * (ring % 2 == 0 ? 1.0 : -0.6)));
            double reach = radius * (1.0 + (RING_GROWS - 1.0) * grown);
            canvas.hoop(Blend.BODY, at, plane, reach, 0.13, ring % 2 == 0 ? light : color, left * 0.9F);
            canvas.hoop(Blend.GLOW, at, plane, reach, 0.24, Ease.deep(color), left);
        }
    }
}
