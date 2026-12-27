package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** A spell leaving a wand: a star opens at the tip and a ring slips off it. */
public final class CastFx extends SpellFx {
    private final double seed = FxStage.random().nextDouble() * Math.PI;

    public CastFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (age > 0) {
            return;
        }
        Vec3d tip = origin();
        Vec3d ahead = target().subtract(tip).normalize();
        Look spark = Look.spark(effect.primaryColor(), Ease.deep(effect.primaryColor()));
        for (int i = FxStage.count(9 * effect.intensity()); i > 0; i--) {
            spark.spawn(tip, ahead.multiply(0.1 + 0.2 * FxStage.random().nextDouble()).add(FxStage.randomDirection().multiply(0.09)));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        Vec3d tip = origin(canvas);
        Vec3d ahead = target(canvas).subtract(tip).normalize();
        float t = age(canvas);
        float flash = 1.0F - Ease.smooth(0.0F, 1.0F, progress(canvas));
        float size = effect.intensity();
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, tip, 0.5 * size, 0.0, effect.primaryColor(), flash * 0.85F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, tip, (0.16 + 0.24 * Ease.out(progress(canvas))) * size, seed, Ease.hot(effect.primaryColor()), flash);
        canvas.disc(FxTexture.RING, Blend.GLOW, tip.add(ahead.multiply(0.12 + 0.13 * t)), ahead, (0.08 + 0.07 * t) * size, seed,
                effect.secondaryColor(), flash * 0.75F);
    }
}
