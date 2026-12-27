package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Two bolts locked together. Each half keeps its caster's colour, and lightning crawls over both. */
public final class ClashFx extends SpellFx {
    private static final int ARCS = 3;
    /** Ticks between fresh lightning. Each arc is redrawn on a different one of them. */
    private static final int ARC_TICKS = 3;
    private static final double KNOT_SPEED = 0.22;
    private static final int PULSE_TICKS = 9;
    private static final double KNOT_SHARE_OF_VIEW = 0.12;

    private final long[] arcSeeds = new long[ARCS * 2];
    private double knot;
    private double previousKnot;

    public ClashFx(SpellVfxPayload effect) {
        super(effect);
        this.knot = effect.balance();
        this.previousKnot = knot;
        for (int i = 0; i < arcSeeds.length; i++) {
            arcSeeds[i] = FxStage.random().nextLong();
        }
    }

    @Override
    protected void act(ClientWorld world) {
        previousKnot = knot;
        knot += (effect.balance() - knot) * KNOT_SPEED;
        Random random = FxStage.random();
        for (int i = 0; i < arcSeeds.length; i++) {
            if (i % ARC_TICKS == age % ARC_TICKS) {
                arcSeeds[i] = random.nextLong();
            }
        }
        Vec3d at = origin().lerp(target(), knot);
        float strength = effect.intensity();
        Look left = Look.spark(0xFFFFFF, effect.primaryColor());
        Look right = Look.spark(0xFFFFFF, effect.secondaryColor());
        for (int i = FxStage.count(9 * strength); i > 0; i--) {
            (i % 2 == 0 ? left : right).spawn(at, FxStage.randomDirection().multiply(0.15 + 0.4 * random.nextDouble()).add(0.0, 0.05, 0.0));
        }
        if (age % 3 == 0) {
            new Look(FxTexture.SMOKE, Blend.BODY).colors(Ease.mix(effect.primaryColor(), effect.secondaryColor(), random.nextFloat()), 0x8090A8)
                    .size(0.3 * strength, 1.0 * strength).alpha(0.4F).life(14, 24).gravity(-0.003F)
                    .spawn(at, FxStage.randomDirection().multiply(0.07));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float shown = presence(canvas, 2.0F, 4.0F);
        float strength = effect.intensity();
        Vec3d from = origin(canvas);
        Vec3d to = target(canvas);
        Vec3d at = from.lerp(to, MathHelper.lerp(canvas.tickDelta(), previousKnot, knot));
        half(canvas, from, at, effect.primaryColor(), 0, t, shown, strength);
        half(canvas, to, at, effect.secondaryColor(), ARCS, t + 40.0F, shown, strength);

        // Smaller for the two who stand close to it, or it would hide everything they look at.
        double size = Math.min(strength, KNOT_SHARE_OF_VIEW * at.distanceTo(canvas.eye()));
        double flicker = Ease.flicker(t * 1.9F, 0.0F);
        int left = Ease.deep(effect.primaryColor());
        int right = Ease.deep(effect.secondaryColor());
        canvas.sprite(FxTexture.SOFT, Blend.BODY, at, 1.0 * size, 0.0, Ease.mix(left, right, 0.5F), shown * 0.6F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, 2.1 * size * flicker, 0.0, left, shown * 0.6F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, 1.8 * size / flicker, 0.0, right, shown * 0.6F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, at, 1.7 * size * flicker, t * 0.05, effect.primaryColor(), shown * 0.9F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, at, 1.4 * size / flicker, 0.7 - t * 0.09, effect.secondaryColor(), shown * 0.9F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, 0.55 * size, 0.0, 0xFFFFFF, shown);
        for (int i = 0; i < 2; i++) {
            float pulse = (t / PULSE_TICKS + i * 0.5F) % 1.0F;
            canvas.sprite(FxTexture.RING, Blend.GLOW, at, (0.3 + 1.2 * Ease.out(pulse)) * size, i * 2.0,
                    i == 0 ? effect.primaryColor() : effect.secondaryColor(), shown * (1.0F - pulse) * (1.0F - pulse) * 0.6F);
        }
    }

    private void half(FxCanvas canvas, Vec3d from, Vec3d at, int color, int firstArc, float t, float shown, float strength) {
        if (from.squaredDistanceTo(at) < 0.01) {
            return;
        }
        int hot = Ease.hot(color);
        double width = strength * Ease.flicker(t, color);
        Vec3d[] line = Paths.waver(from, at, 0.09 * strength, t * 1.6F);
        canvas.ribbon(FxTexture.WISP, Blend.BODY, line, 0.42 * width, Taper.START, color, color, shown * 0.6F, -t * 0.15, 2.4);
        canvas.ribbon(FxTexture.BEAM, Blend.BODY, line, 0.4 * width, Taper.START, color, color, shown * 0.95F, -t * 0.28, 2.0);
        canvas.ribbon(FxTexture.BEAM, Blend.GLOW, line, 0.62 * width, Taper.START, color, color, shown * 0.95F, -t * 0.4, 2.9);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, line, 0.15 * width, Taper.START, hot, 0xFFFFFF, shown, -t * 0.6, 1.7);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, from, 0.8 * width, 0.0, color, shown * 0.9F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, from, 0.7 * width, t * 0.08, hot, shown);
        for (int i = 0; i < ARCS; i++) {
            Random arcRandom = Random.create(arcSeeds[firstArc + i]);
            // Every arc is born bright and has all but died when the next one replaces it.
            float left = 1.0F - ((t + ARC_TICKS * 40 - firstArc - i) % ARC_TICKS) / ARC_TICKS;
            lightning(canvas, arcRandom, from, at, color, shown * (0.35F + 0.65F * left), strength);
        }
    }

    private static void lightning(FxCanvas canvas, Random random, Vec3d from, Vec3d to, int color, float alpha, float strength) {
        Vec3d[] bolt = Paths.jagged(random, from, to, 0.085);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, bolt, 0.2 * strength, Taper.NONE, color, color, alpha * 0.6F, 0.0, 2.0);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, bolt, 0.055 * strength, Taper.NONE, 0xFFFFFF, Ease.hot(color), alpha, 0.0, 2.0);
        for (int fork = 0; fork < 2; fork++) {
            Vec3d start = bolt[1 + random.nextInt(bolt.length - 2)];
            Vec3d end = start.add(to.subtract(from).multiply(0.12 + 0.1 * random.nextDouble()))
                    .add(FxStage.randomDirection(random).multiply(0.5 + 0.7 * random.nextDouble()));
            Vec3d[] branch = Paths.jagged(random, start, end, 0.14);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, branch, 0.13 * strength, Taper.ENDS, color, color, alpha * 0.45F, 0.0, 2.0);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, branch, 0.035 * strength, Taper.ENDS, 0xFFFFFF, color, alpha * 0.9F, 0.0, 2.0);
        }
    }
}
