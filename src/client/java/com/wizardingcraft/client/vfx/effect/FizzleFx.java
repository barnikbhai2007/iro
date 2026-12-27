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

/** A spell that came to nothing. */
public final class FizzleFx extends SpellFx {
    private static final int SMOKE = 0x8C8F9C;
    private static final int SOOT = 0x5A5C68;

    public FizzleFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (age > 0) {
            return;
        }
        Vec3d tip = origin();
        Vec3d ahead = target().subtract(tip).normalize();
        Look puff = new Look(FxTexture.SMOKE, Blend.BODY).colors(SMOKE, SOOT).size(0.05, 0.2).alpha(0.7F).life(10, 18).drag(0.84F).gravity(-0.003F);
        for (int i = FxStage.count(5); i > 0; i--) {
            puff.spawn(tip, ahead.multiply(0.05).add(FxStage.randomDirection().multiply(0.025)));
        }
        Look ember = Look.spark(effect.primaryColor(), SOOT).gravity(0.03F).life(8, 16);
        for (int i = FxStage.count(6); i > 0; i--) {
            ember.spawn(tip, ahead.multiply(0.05).add(FxStage.randomDirection().multiply(0.06)));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float flash = 1.0F - Ease.smooth(0.0F, 0.6F, progress(canvas));
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, origin(canvas), 0.16, 0.0, effect.primaryColor(), flash * 0.5F);
    }
}
