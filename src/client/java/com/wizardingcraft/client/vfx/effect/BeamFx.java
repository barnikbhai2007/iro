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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** A bolt: it races to its target, hangs in the air for a moment and breaks up into wisps. */
public final class BeamFx extends SpellFx {
    private static final double BLOCKS_PER_TICK = 6.0;
    private static final float IMPACT_TICKS = 9.0F;

    private final float seed = FxStage.random().nextFloat() * 100.0F;
    private boolean landed;

    public BeamFx(SpellVfxPayload effect) {
        super(effect);
    }

    private float travelTicks(double length) {
        return isLasting() ? 0.5F : (float) MathHelper.clamp(length / BLOCKS_PER_TICK, 0.8, 4.0);
    }

    @Override
    protected void act(ClientWorld world) {
        Vec3d from = origin();
        Vec3d to = target();
        Vec3d along = to.subtract(from);
        double length = along.length();
        if (length < 0.05) {
            return;
        }
        Vec3d direction = along.multiply(1.0 / length);
        Random random = FxStage.random();
        float strength = effect.intensity();
        int hot = Ease.hot(effect.primaryColor());
        Look spark = Look.spark(hot, effect.primaryColor());

        if (age == 0) {
            for (int i = FxStage.count(10 * strength); i > 0; i--) {
                spark.spawn(from, direction.multiply(0.2 + 0.25 * random.nextDouble()).add(FxStage.randomDirection().multiply(0.12)));
            }
        }
        double reached = Math.min(1.0, (age + 1) / travelTicks(length));
        double shed = isLasting() ? 0.35 : age < 5 ? 1.0 : 0.25;
        Look glint = Look.of(Shape.SPARKLE, Blend.GLOW).colors(hot, effect.secondaryColor()).size(0.13, 0.03)
                .gravity(0.004F).drag(0.88F).life(10, 24).twinkles();
        for (int i = FxStage.count(length * reached * shed); i > 0; i--) {
            Vec3d spot = from.add(along.multiply(random.nextDouble() * reached));
            glint.spawn(spot.add(FxStage.randomDirection().multiply(0.12)), FxStage.randomDirection().multiply(0.05).add(direction.multiply(0.06)));
        }

        boolean arrives = !landed && reached >= 1.0;
        if (arrives || isLasting() && age % 2 == 0) {
            landed = true;
            Basis around = Basis.facing(direction);
            for (int i = FxStage.count((isLasting() ? 3 : 26) * strength); i > 0; i--) {
                Vec3d aside = around.at(random.nextDouble() * Math.PI * 2.0, 0.08 + 0.26 * random.nextDouble());
                spark.spawn(to, aside.subtract(direction.multiply(0.05 + 0.24 * random.nextDouble())).add(0.0, 0.07, 0.0));
            }
        }
        if (arrives) {
            Look puff = new Look(FxTexture.SMOKE, Blend.BODY).colors(effect.primaryColor(), effect.secondaryColor())
                    .size(0.2 * strength, 0.75 * strength).alpha(0.5F).life(12, 20).drag(0.86F);
            for (int i = FxStage.count(4); i > 0; i--) {
                puff.spawn(to, FxStage.randomDirection().multiply(0.05).subtract(direction.multiply(0.06)));
            }
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        Vec3d from = origin(canvas);
        Vec3d target = target(canvas);
        Vec3d along = target.subtract(from);
        double length = along.length();
        if (length < 0.05) {
            return;
        }
        Vec3d direction = along.multiply(1.0 / length);
        float t = age(canvas);
        float arrival = travelTicks(length);
        float strength = effect.intensity();
        int primary = effect.primaryColor();
        int secondary = effect.secondaryColor();
        int hot = Ease.hot(primary);

        double reached = Math.min(1.0, t / arrival);
        Vec3d head = from.add(along.multiply(reached));
        float bolt = isLasting() ? presence(canvas, 2.0F, 4.0F) : 1.0F - Ease.smooth(0.25F, 0.85F, progress(canvas));
        float haze = isLasting() ? bolt : 1.0F - Ease.smooth(0.45F, 1.0F, progress(canvas));
        float swell = isLasting() ? Ease.flicker(t, seed) : 1.25F - 0.35F * Ease.out(progress(canvas));
        float width = strength * swell;

        Vec3d[] line = Paths.waver(from, head, 0.05 * strength, t + seed);
        canvas.ribbon(FxTexture.WISP, Blend.BODY, line, (0.24 + 0.5 * progress(canvas)) * strength, Taper.ENDS, primary, secondary,
                haze * 0.55F, -t * 0.06, 2.6);
        canvas.ribbon(FxTexture.BEAM, Blend.BODY, line, 0.34 * width, Taper.START, primary, primary, bolt * 0.95F, -t * 0.22, 2.2);
        canvas.ribbon(FxTexture.BEAM, Blend.GLOW, line, 0.5 * width, Taper.START, primary, secondary, bolt * 0.9F, -t * 0.31, 3.1);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, line, 0.13 * width, Taper.START, hot, 0xFFFFFF, bolt, -t * 0.5, 1.7);
        for (int strand = 0; strand < 2; strand++) {
            Vec3d[] coil = Paths.coil(from, head, 0.2 * width, 0.42, strand * Math.PI - t * 0.62 + seed);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, coil, 0.055 * strength, Taper.ENDS, secondary, primary, bolt * 0.85F, -t * 0.2, 1.3);
        }

        if (reached < 1.0) {
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, head, 0.85 * strength, 0.0, primary, 0.9F);
            canvas.sprite(FxTexture.FLARE, Blend.GLOW, head, 0.8 * strength, t * 0.3, hot, 1.0F);
        }
        muzzle(canvas, from, direction, t, bolt);
        impact(canvas, target, direction, t - arrival, bolt);
    }

    private void muzzle(FxCanvas canvas, Vec3d at, Vec3d direction, float t, float bolt) {
        float flash = isLasting() ? bolt * 0.55F * Ease.flicker(t * 1.6F, seed) : 1.0F - Ease.smooth(0.0F, 7.0F, t);
        if (flash <= 0.0F) {
            return;
        }
        float strength = effect.intensity();
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, 0.55 * strength, 0.0, effect.primaryColor(), flash * 0.8F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, at, (0.35 + 0.3 * flash) * strength, seed, Ease.hot(effect.primaryColor()), flash);
        if (!isLasting()) {
            // A ring of pressure slips off the wand and widens as it goes.
            canvas.disc(FxTexture.RING, Blend.GLOW, at.add(direction.multiply(0.25 + 0.16 * t)), direction,
                    (0.12 + 0.1 * t) * strength, seed, effect.secondaryColor(), flash * 0.8F);
        }
    }

    private void impact(FxCanvas canvas, Vec3d at, Vec3d direction, float since, float bolt) {
        if (since < 0.0F) {
            return;
        }
        float strength = effect.intensity();
        float flash = isLasting() ? bolt * 0.8F * Ease.flicker(since * 1.3F, seed + 3.0F) : 1.0F - Ease.smooth(0.0F, IMPACT_TICKS, since);
        float opened = Ease.out(since / IMPACT_TICKS);
        double pull = 0.45;
        canvas.sprite(FxTexture.SOFT, Blend.BODY, at, 0.8 * strength, 0.0, effect.primaryColor(), flash * 0.5F, pull);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, 1.35 * strength, 0.0, effect.primaryColor(), flash, pull);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, at, (0.7 + 0.5 * flash) * strength, seed * 2.0, Ease.hot(effect.primaryColor()), flash, pull);
        if (!isLasting()) {
            canvas.disc(FxTexture.RING, Blend.GLOW, at.subtract(direction.multiply(0.12)), direction, (0.2 + 1.1 * opened) * strength,
                    seed, effect.secondaryColor(), flash * 0.9F);
        }
    }
}
