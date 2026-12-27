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

/** Hearts that float up one after another from around somebody who has just been healed. */
public final class HeartsFx extends SpellFx {
    private static final int RISING_TICKS = 9;

    public HeartsFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (age >= RISING_TICKS) {
            return;
        }
        Look heart = Look.of(Shape.HEART, Blend.BODY).colors(Ease.mix(effect.primaryColor(), 0xFF3F78, 0.55F), effect.primaryColor()).size(0.09, 0.16)
                .gravity(-0.002F).drag(0.95F).life(20, 34).swirl(0.008F).upright().lingers();
        Look shine = Look.of(Shape.SPARKLE, Blend.GLOW).colors(effect.secondaryColor(), effect.primaryColor()).size(0.13, 0.03)
                .gravity(-0.003F).drag(0.95F).life(14, 28).twinkles();
        int due = Math.round(effect.intensity() * (age + 1) / RISING_TICKS) - Math.round(effect.intensity() * age / RISING_TICKS);
        for (int i = FxStage.count(due); i > 0; i--) {
            Vec3d out = FxStage.randomDirection().multiply(0.55, 0.45, 0.55);
            heart.spawn(origin().add(out), new Vec3d(out.x * 0.03, 0.05 + 0.03 * FxStage.random().nextDouble(), out.z * 0.03));
            for (int spark = 0; spark < 2; spark++) {
                shine.spawn(origin().add(FxStage.randomDirection().multiply(0.7)), new Vec3d(0.0, 0.05, 0.0));
            }
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float glow = 1.0F - Ease.smooth(0.0F, 1.0F, progress(canvas));
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, origin(canvas), 1.5, 0.0, effect.primaryColor(), glow * 0.55F, 0.6);
    }
}
