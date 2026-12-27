package com.wizardingcraft.client.vfx.effect;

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

/** A handful of sparks thrown one way. They bounce where they land. */
public final class SparksFx extends SpellFx {
    public SparksFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (age > 0) {
            return;
        }
        Vec3d from = origin();
        Vec3d way = target().subtract(from).multiply(0.12);
        Random random = FxStage.random();
        Look spark = Look.spark(effect.primaryColor(), Ease.deep(effect.primaryColor())).bounces().life(16, 30);
        Look star = Look.of(Shape.SPARKLE, Blend.GLOW).colors(effect.secondaryColor(), effect.primaryColor()).size(0.14, 0.04)
                .gravity(0.02F).drag(0.94F).life(14, 26).twinkles();
        for (int i = FxStage.count(effect.intensity()); i > 0; i--) {
            Vec3d velocity = way.multiply(0.35 + 0.9 * random.nextDouble()).add(FxStage.randomDirection().multiply(0.09));
            (i % 3 == 0 ? star : spark).spawn(from, velocity);
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float flash = 1.0F - Ease.smooth(0.0F, 0.55F, progress(canvas));
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, origin(canvas), 0.55, 0.0, effect.primaryColor(), flash * 0.8F, 0.3);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, origin(canvas), 0.4, 0.4, effect.secondaryColor(), flash, 0.3);
    }
}
