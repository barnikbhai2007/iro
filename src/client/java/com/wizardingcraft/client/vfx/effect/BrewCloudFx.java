package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.GroundPatch;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** A bottle has burst: glass and drops fly, a ring runs over the ground, and coloured steam stays behind. */
public final class BrewCloudFx extends SpellFx {
    private static final int SPREAD_TICKS = 7;
    /** Smaller clouds are only smoke, without a bottle. */
    private static final float BOTTLE = 2.0F;

    private GroundPatch ground;

    public BrewCloudFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        double reach = effect.intensity();
        Random random = FxStage.random();
        if (age == 0) {
            ground = GroundPatch.find(world, origin(), reach, 2.5);
            if (reach > BOTTLE) {
                shatter(random);
            }
        }
        if (age < SPREAD_TICKS) {
            for (int i = FxStage.count(3.0 + reach * 1.6); i > 0; i--) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double speed = reach * (0.05 + 0.13 * random.nextDouble());
                puff(i).spawn(origin().add(0.0, 0.15, 0.0), new Vec3d(Math.cos(angle) * speed, 0.015 + 0.05 * random.nextDouble(), Math.sin(angle) * speed));
            }
        } else if (ticksLeft() > 24 && age % 2 == 0) {
            puff(age).alpha(0.32F).spawn(origin().add(somewhere(random, reach * 0.85)).add(0.0, 0.1, 0.0), new Vec3d(0.0, 0.018, 0.0));
        }
        if (ticksLeft() > 14) {
            for (int i = FxStage.count(0.3 + reach * 0.22); i > 0; i--) {
                Look.of(i % 3 == 0 ? Shape.BUBBLE : Shape.SPARKLE, Blend.GLOW).colors(effect.secondaryColor(), effect.primaryColor()).size(0.12, 0.03).life(18, 34)
                        .gravity(-0.0015F).drag(0.96F).twinkles().spawn(origin().add(somewhere(random, reach)).add(0.0, 0.2, 0.0), new Vec3d(0.0, 0.03, 0.0));
            }
        }
    }

    private Look puff(int number) {
        int rgb = Ease.mix(effect.primaryColor(), effect.secondaryColor(), number % 3 * 0.4F);
        return Look.smoke(rgb).size(0.35, 0.95).alpha(0.5F).life(26, 48).drag(0.85F).gravity(-0.0004F).swirl(0.004F);
    }

    private void shatter(Random random) {
        Look glass = Look.of(Shape.SHARD, Blend.BODY).colors(0xFFFFFF, effect.secondaryColor()).size(0.1, 0.07).life(16, 28).gravity(0.045F).drag(0.98F).spin(0.4F).bounces();
        Look drop = Look.of(Shape.DROPLET, Blend.BODY).colors(effect.primaryColor(), effect.secondaryColor()).size(0.13, 0.05).life(14, 26).gravity(0.04F).drag(0.98F);
        for (int i = FxStage.count(38.0); i > 0; i--) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double speed = 0.08 + 0.2 * random.nextDouble();
            (i % 3 == 0 ? glass : drop).spawn(origin().add(0.0, 0.2, 0.0), new Vec3d(Math.cos(angle) * speed, 0.16 + 0.26 * random.nextDouble(), Math.sin(angle) * speed));
        }
    }

    private static Vec3d somewhere(Random random, double reach) {
        double angle = random.nextDouble() * Math.PI * 2.0;
        double out = reach * Math.sqrt(random.nextDouble());
        return new Vec3d(Math.cos(angle) * out, 0.0, Math.sin(angle) * out);
    }

    @Override
    protected void draw(FxCanvas canvas) {
        if (ground == null || ground.isEmpty()) {
            return;
        }
        float t = age(canvas);
        float shown = presence(canvas, 5.0F, 18.0F);
        double reach = effect.intensity() * Ease.out(Math.min(1.0F, t / 10.0F));
        int deep = Ease.deep(effect.primaryColor());
        canvas.decal(ground, FxTexture.SOFT, Blend.BODY, reach, 0.0, effect.primaryColor(), shown * 0.55F);
        canvas.decal(ground, FxTexture.CAUSTICS, Blend.GLOW, reach * 0.95, t * 0.008, effect.secondaryColor(), shown * 0.35F);
        canvas.decal(ground, FxTexture.GLOW, Blend.GLOW, reach * 1.1, 0.0, deep, shown * 0.6F);
        float wave = Ease.clamp(t / 12.0F);
        if (wave < 1.0F) {
            canvas.hoop(ground, Blend.GLOW, effect.intensity() * Ease.out(wave), 0.5, effect.secondaryColor(), 1.0F - wave);
        }
    }
}
