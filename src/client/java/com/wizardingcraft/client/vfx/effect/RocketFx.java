package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** A rocket that climbs, slower and slower, and then opens into something. */
abstract class RocketFx extends Fx {
    private static final int TAIL_POINTS = 9;
    private static final double TAIL_TICKS = 7.0;
    private static final double WOBBLE = 0.22;
    private static final int SPARK = 0xFFD36B;
    private static final int EMBER = 0xFF6A1E;
    private static final int SMOKE = 0xB9B4C6;

    protected final int primary;
    protected final int secondary;
    protected final float size;
    protected final Vec3d middle;
    private final Vec3d from;
    private final Basis across;
    private final int climbs;
    private final double twist;

    RocketFx(SpellVfxPayload effect) {
        this.primary = effect.primaryColor();
        this.secondary = effect.secondaryColor();
        this.size = effect.intensity();
        this.from = effect.origin().pos();
        this.middle = effect.target().pos();
        this.climbs = Math.max(1, effect.durationTicks());
        this.across = Basis.facing(middle.subtract(from));
        this.twist = FxStage.random().nextDouble() * Math.PI * 2.0;
    }

    /** How long it lasts after it has opened. */
    protected abstract int lasts();

    /** @param since ticks since it opened. The first time it is 0 */
    protected abstract void burn(ClientWorld world, int since);

    protected abstract void drawOpen(FxCanvas canvas, float since);

    @Override
    protected final boolean tick(ClientWorld world) {
        if (age < climbs) {
            Vec3d tail = placeAt(age);
            Vec3d down = tail.subtract(placeAt(age + 1.0)).multiply(0.35);
            for (int i = FxStage.count(3.0); i > 0; i--) {
                Look.spark(SPARK, EMBER).life(8, 16).gravity(0.012F).spawn(tail, down.add(FxStage.randomDirection().multiply(0.07)));
            }
            Look.smoke(SMOKE).size(0.14, 0.5).alpha(0.4F).life(18, 30).spawn(tail, down.multiply(0.3));
            return true;
        }
        burn(world, age - climbs);
        return age - climbs < lasts();
    }

    private Vec3d placeAt(double ticks) {
        double t = Math.clamp(ticks / climbs, 0.0, 1.0);
        Vec3d on = from.lerp(middle, t * (2.0 - t));
        return on.add(across.at(twist + ticks * 0.9, WOBBLE * (1.0 - t) * Math.min(1.0, ticks / 3.0)));
    }

    @Override
    protected final void draw(FxCanvas canvas) {
        float t = age(canvas);
        if (t < climbs + TAIL_TICKS) {
            drawRocket(canvas, t);
        }
        if (t >= climbs) {
            drawOpen(canvas, t - climbs);
        }
    }

    private void drawRocket(FxCanvas canvas, float t) {
        Vec3d[] tail = new Vec3d[TAIL_POINTS];
        for (int i = 0; i < TAIL_POINTS; i++) {
            tail[i] = placeAt(Math.min(climbs, t - TAIL_TICKS * (1.0 - (double) i / (TAIL_POINTS - 1))));
        }
        canvas.ribbon(FxTexture.PLAIN, Blend.BODY, tail, 0.09, Taper.TAIL, EMBER, SPARK, 0.95F, 0.0, 1.0);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, tail, 0.3, Taper.TAIL, EMBER, primary, 0.8F, 0.0, 1.0);
        if (t < climbs) {
            canvas.sprite(FxTexture.FLARE, Blend.GLOW, tail[TAIL_POINTS - 1], 0.9 * Ease.flicker(t, (float) twist), t * 0.2, SPARK, 0.9F);
        }
    }

    /** The first instant, which lights everything up. */
    protected final void drawFlash(FxCanvas canvas, float since, int rgb) {
        float left = 1.0F - Ease.clamp(since / 6.0F);
        if (left > 0.0F) {
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, middle, size * (0.7 + 0.5 * Ease.out(since / 6.0F)), 0.0, rgb, left * 0.8F);
            canvas.sprite(FxTexture.FLARE, Blend.GLOW, middle, size * 0.6 * left, twist, Ease.hot(rgb), left);
        }
    }
}
