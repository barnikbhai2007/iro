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

/** A star of light that opens at once: a glare, needles of light, a ring and a shower of sparks. */
public final class BurstFx extends SpellFx {
    private static final int NEEDLES = 18;

    private final Vec3d[] needles = new Vec3d[NEEDLES];
    private final float[] reaches = new float[NEEDLES];
    private final double turn = FxStage.random().nextDouble() * Math.PI;

    public BurstFx(SpellVfxPayload effect) {
        super(effect);
        for (int i = 0; i < NEEDLES; i++) {
            needles[i] = FxStage.randomDirection();
            reaches[i] = 0.5F + 0.7F * FxStage.random().nextFloat();
        }
    }

    @Override
    protected void act(ClientWorld world) {
        if (age > 0) {
            return;
        }
        Random random = FxStage.random();
        Vec3d at = origin();
        float size = effect.intensity();
        int hot = Ease.hot(effect.primaryColor());
        Look spark = Look.spark(hot, effect.secondaryColor()).life(12, 28);
        for (int i = FxStage.count(44 * size); i > 0; i--) {
            spark.spawn(at, FxStage.randomDirection().multiply((0.16 + 0.42 * random.nextDouble()) * Math.sqrt(size)).add(0.0, 0.05, 0.0));
        }
        Look glint = Look.of(Shape.SPARKLE, Blend.GLOW).colors(0xFFFFFF, effect.primaryColor()).size(0.2 * size, 0.04)
                .drag(0.84F).life(14, 34).twinkles();
        for (int i = FxStage.count(16 * size); i > 0; i--) {
            glint.spawn(at.add(FxStage.randomDirection().multiply(0.3 * size)), FxStage.randomDirection().multiply(0.15 * size));
        }
        Look puff = new Look(FxTexture.SMOKE, Blend.BODY).colors(effect.primaryColor(), Ease.mix(effect.secondaryColor(), 0x203040, 0.3F))
                .size(0.35 * size, 1.05 * size).alpha(0.55F).life(14, 26).drag(0.84F);
        for (int i = FxStage.count(9); i > 0; i--) {
            puff.spawn(at, FxStage.randomDirection().multiply(0.13 * size));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float p = progress(canvas);
        float opened = Ease.out(p * 1.4F);
        float fade = (1.0F - p) * (1.0F - p);
        float size = effect.intensity();
        Vec3d at = origin(canvas);
        int primary = effect.primaryColor();
        int hot = Ease.hot(primary);
        double pull = 0.4 * size;

        canvas.sprite(FxTexture.SOFT, Blend.BODY, at, (0.7 + 0.9 * opened) * size, 0.0, primary, fade * 0.65F, pull);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, (1.2 + 1.6 * opened) * size, 0.0, primary, fade, pull);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, at, (2.1 - 0.9 * p) * size, turn, hot, fade, pull);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, at, (1.3 - 0.4 * p) * size, turn + 0.6, effect.secondaryColor(), fade * 0.8F, pull);
        canvas.sprite(FxTexture.RING, Blend.GLOW, at, 1.7 * size * opened, turn, effect.secondaryColor(), fade * fade * 0.6F, pull);
        for (int i = 0; i < NEEDLES; i++) {
            double far = 1.9 * size * reaches[i] * opened;
            double near = far * Ease.clamp(p * 1.3F);
            canvas.streak(FxTexture.SPARK, Blend.GLOW, at.add(needles[i].multiply(near)), at.add(needles[i].multiply(far)),
                    0.07 * size, i % 3 == 0 ? 0xFFFFFF : primary, 1.0F - p);
        }
    }
}
