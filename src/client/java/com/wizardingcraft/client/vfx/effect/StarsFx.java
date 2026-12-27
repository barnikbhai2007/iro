package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** What somebody sees after a blow to the head: stars, going round and round. */
public final class StarsFx extends SpellFx {
    private static final int STARS = 4;
    private static final double TURN_PER_TICK = 0.2;
    private static final double TRAIL = 0.95;
    private static final int TRAIL_POINTS = 8;

    public StarsFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        // The stars themselves are all there is.
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float presence = presence(canvas, 5.0F, 8.0F);
        double radius = effect.intensity() * (0.4 + 0.6 * Ease.outBack(Math.min(1.0F, t / 8.0F)));
        Vec3d middle = origin(canvas);
        for (int star = 0; star < STARS; star++) {
            double angle = t * TURN_PER_TICK + Math.PI * 2.0 * star / STARS;
            Vec3d[] trail = new Vec3d[TRAIL_POINTS + 1];
            for (int i = 0; i <= TRAIL_POINTS; i++) {
                trail[i] = onOrbit(middle, radius, angle - TRAIL * (1.0 - (double) i / TRAIL_POINTS));
            }
            Vec3d at = trail[TRAIL_POINTS];
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, trail, 0.05, Taper.TAIL, effect.primaryColor(), effect.secondaryColor(), presence * 0.7F, 0.0, 1.0);
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, 0.24, 0.0, effect.primaryColor(), presence * 0.5F);
            canvas.sprite(FxTexture.SHAPES, Blend.BODY, Shape.STAR.ordinal(), at, 0.13, Math.sin(t * 0.3 + star) * 0.35, effect.primaryColor(), presence);
        }
    }

    /** A tilted circle, so that the stars dip in front and rise behind. */
    private static Vec3d onOrbit(Vec3d middle, double radius, double angle) {
        return middle.add(Math.cos(angle) * radius, Math.sin(angle * 1.0 + 0.7) * radius * 0.22, Math.sin(angle) * radius);
    }
}
