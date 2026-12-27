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

/** Wicklight: a small steady flame off the tip of a wand. */
public final class WickFx extends SpellFx {
    private static final float FRAMES_PER_TICK = 0.8F;
    private static final double SIZE = 0.15;

    private final float seed = FxStage.random().nextFloat() * 10.0F;

    public WickFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (FxStage.random().nextInt(5) == 0 && FxStage.count(1) > 0) {
            Look.spark(effect.secondaryColor(), 0xFF7A2A).gravity(-0.004F).drag(0.9F).life(10, 20)
                    .spawn(origin().add(0.0, SIZE * 0.6, 0.0), FxStage.randomDirection().multiply(0.012).add(0.0, 0.02, 0.0));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float presence = presence(canvas, 5.0F, 5.0F);
        double size = SIZE * effect.intensity() * (0.4 + 0.6 * Ease.outBack(Math.min(1.0F, t / 7.0F))) * (0.5 + 0.5 * presence);
        float flicker = Ease.flicker(t, seed);
        Vec3d tip = origin(canvas);
        Vec3d heart = tip.add(0.0, size * 0.55, 0.0);
        int frame = (int) (t * FRAMES_PER_TICK) % FxTexture.FLAME.frames();

        canvas.sprite(FxTexture.SOFT, Blend.GLOW, heart, size * 7.0 * flicker, 0.0, effect.secondaryColor(), presence * 0.32F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, heart, size * 2.6 * flicker, 0.0, effect.secondaryColor(), presence * 0.75F);
        canvas.sprite(FxTexture.FLAME, Blend.BODY, frame, heart, size * 1.15, 0.0, effect.secondaryColor(), presence);
        canvas.sprite(FxTexture.FLAME, Blend.GLOW, frame, heart, size, 0.0, effect.primaryColor(), presence);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, tip, size * 0.8, 0.0, 0xFFFFFF, presence * 0.9F);
    }
}
