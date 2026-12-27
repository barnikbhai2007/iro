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

/** A bell of bronze light that swings once over whatever it struck, while its toll rolls outward. */
public final class TollFx extends SpellFx {
    /** Radius and height, from the crown down to the lip. */
    private static final double[][] BELL = {{0.0, 1.0}, {0.2, 0.98}, {0.34, 0.82}, {0.4, 0.5}, {0.48, 0.24}, {0.64, 0.0}};
    private static final int SIDES = 10;
    private static final int RINGS = 3;
    private static final float RING_DELAY = 3.5F;
    private static final float RING_TICKS = 13.0F;
    private static final double SWING = 0.55;
    /** Deeper than the spell's own colour, which the glow on top brings back. */
    private static final int BRONZE = 0xD98A1C;

    public TollFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (age > 0) {
            return;
        }
        Look spark = Look.spark(Ease.hot(effect.primaryColor()), effect.primaryColor()).bounces();
        Look chip = Look.of(Shape.CHIP, Blend.BODY).colors(effect.primaryColor(), effect.primaryColor()).size(0.09, 0.05)
                .gravity(0.04F).bounces().life(18, 34);
        for (int i = FxStage.count(26 * effect.intensity()); i > 0; i--) {
            Vec3d way = FxStage.randomDirection();
            (i % 3 == 0 ? chip : spark).spawn(origin().add(way.multiply(0.3)), way.multiply(0.16 + 0.12 * FxStage.random().nextDouble()).add(0.0, 0.08, 0.0));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        Vec3d at = origin(canvas);
        float t = age(canvas);
        float size = effect.intensity();
        Vec3d flight = at.subtract(target(canvas));
        Vec3d level = new Vec3d(flight.x, 0.0, flight.z);
        level = level.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : level.normalize();

        float bell = Ease.smooth(0.0F, 2.0F, t) * (1.0F - Ease.smooth(0.45F, 0.95F, progress(canvas)));
        double angle = SWING * Math.cos(t * 0.55) * Math.exp(-t * 0.07);
        Vec3d axis = new Vec3d(level.x * Math.sin(angle), Math.cos(angle), level.z * Math.sin(angle));
        double height = 1.7 * size * (0.7 + 0.3 * Ease.outBack(Math.min(1.0F, t / 5.0F)));
        // Hung from its crown, so that the lip does the swinging.
        Vec3d foot = at.add(0.0, height * 0.55, 0.0).subtract(axis.multiply(height));
        Solids.lathe(canvas, Blend.BODY, foot, axis, BELL, height, SIDES, 0.3, BRONZE, bell * 0.66F);
        Solids.lathe(canvas, Blend.GLOW, foot, axis, BELL, height, SIDES, 0.3, effect.primaryColor(), bell * 0.16F);
        Basis around = Basis.facing(axis);
        for (int side = 0; side < SIDES; side++) {
            double from = 0.3 + Math.PI * 2.0 * side / SIDES;
            double to = 0.3 + Math.PI * 2.0 * (side + 1) / SIDES;
            canvas.line(foot.add(around.at(from, 0.64 * height)), foot.add(around.at(to, 0.64 * height)), 0.022 * size, effect.secondaryColor(), bell);
        }

        for (int ring = 0; ring < RINGS; ring++) {
            float since = (t - ring * RING_DELAY) / RING_TICKS;
            if (since <= 0.0F || since >= 1.0F) {
                continue;
            }
            double radius = (0.5 + 2.6 * Ease.out(since)) * size;
            float strength = (1.0F - since) * (1.0F - 0.22F * ring);
            canvas.disc(FxTexture.RING, Blend.BODY, foot, axis, radius, ring, effect.primaryColor(), strength * 0.55F);
            canvas.disc(FxTexture.RING, Blend.GLOW, foot, axis, radius, ring, effect.secondaryColor(), strength * 0.9F);
        }
        float flash = 1.0F - Ease.smooth(0.0F, 7.0F, t);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, 1.9 * size, 0.0, effect.primaryColor(), flash * 0.8F, 0.5);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, at, 1.1 * size, 0.2, effect.secondaryColor(), flash, 0.5);
    }
}
