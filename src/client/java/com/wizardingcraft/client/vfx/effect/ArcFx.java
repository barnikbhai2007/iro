package com.wizardingcraft.client.vfx.effect;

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

/** A shooting star on a golden thread: it leaves the origin, climbs over in an arc and comes down on the target. */
public final class ArcFx extends SpellFx {
    private static final int POINTS = 36;
    /** How much of the way the tail covers, and how long it takes to arrive after the star. */
    private static final double TAIL = 0.42;
    private static final float FADE_TICKS = 6.0F;

    public ArcFx(SpellVfxPayload effect) {
        super(effect);
    }

    /** Runs like the things that Lodecall sets in motion: slow, fast, slow. */
    private float gone(float t) {
        return Ease.smooth(0.0F, effect.durationTicks() - FADE_TICKS, t);
    }

    private Vec3d at(Vec3d from, Vec3d to, double share) {
        return from.lerp(to, share).add(0.0, Math.sin(share * Math.PI) * effect.intensity(), 0.0);
    }

    @Override
    protected void act(ClientWorld world) {
        float share = gone(age);
        if (share >= 1.0F) {
            return;
        }
        Look star = Look.of(Shape.SPARKLE, Blend.GLOW).colors(effect.secondaryColor(), effect.primaryColor()).size(0.15, 0.04)
                .gravity(0.004F).drag(0.92F).life(12, 24).twinkles();
        Look dust = Look.of(Shape.DOT, Blend.GLOW).colors(effect.primaryColor(), effect.primaryColor()).size(0.05, 0.02).gravity(0.012F).life(12, 22);
        for (int i = FxStage.count(3.0); i > 0; i--) {
            Vec3d spot = at(origin(), target(), Math.max(0.0, share - 0.05 * FxStage.random().nextDouble()));
            (i % 2 == 0 ? dust : star).spawn(spot, FxStage.randomDirection().multiply(0.045));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        Vec3d from = origin(canvas);
        Vec3d to = target(canvas);
        int primary = effect.primaryColor();
        int secondary = effect.secondaryColor();
        float landed = Ease.clamp((t - effect.durationTicks() + FADE_TICKS) / FADE_TICKS);
        float left = 1.0F - landed;
        double head = gone(t);
        double tail = Math.max(0.0, head - TAIL * left);

        // The whole way first, as a hair-thin line that is there at once.
        Vec3d[] way = new Vec3d[POINTS + 1];
        Vec3d[] trail = new Vec3d[POINTS + 1];
        for (int i = 0; i <= POINTS; i++) {
            double share = (double) i / POINTS;
            way[i] = at(from, to, share);
            trail[i] = at(from, to, tail + (head - tail) * share);
        }
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, way, 0.03, Taper.ENDS, primary, secondary, 0.45F * left * Ease.clamp(t / 3.0F), -t * 0.1, 1.0);
        canvas.ribbon(FxTexture.STRAND, Blend.BODY, trail, 0.12, Taper.TAIL, primary, primary, left, 0.0, 1.5);
        canvas.ribbon(FxTexture.WISP, Blend.GLOW, trail, 0.26, Taper.TAIL, primary, primary, left * 0.75F, -t * 0.15, 1.8);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, trail, 0.06, Taper.TAIL, secondary, 0xFFFFFF, left, 0.0, 1.5);

        Vec3d star = trail[POINTS];
        float shine = left * Ease.clamp(t + 0.5F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, star, 0.75, 0.0, primary, shine * 0.9F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, star, 0.55, t * 0.12, secondary, shine);
        if (landed > 0.0F) {
            canvas.sprite(FxTexture.RING, Blend.GLOW, to, 0.2 + 0.55 * Ease.out(landed), t * 0.05, primary, left);
        }
    }
}
