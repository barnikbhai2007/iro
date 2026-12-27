package com.wizardingcraft.client.vfx.effect.bolt;

import com.wizardingcraft.client.vfx.effect.Solids;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import net.minecraft.util.math.Vec3d;

/** Shoreshatter: a white-hot ball that drags fire and smoke behind it. */
final class EmberBolt extends BoltStyle {
    private static final int FLAME = 0xFF7B1E;
    private static final int GOLD = 0xFFC24A;

    @Override
    float trailTicks() {
        return 6.0F;
    }

    @Override
    void shed(BoltFx bolt, Vec3d from, Vec3d to) {
        double size = bolt.size();
        Look fire = new Look(FxTexture.FIREBALL, Blend.BODY).size(0.24 * size, 0.46 * size).life(7, 13).drag(0.86F).gravity(-0.006F).spin(0.08F);
        Look smoke = Look.smoke(0x4A4040).size(0.2 * size, 0.62 * size).alpha(0.5F).life(16, 28).gravity(-0.004F).fadeIn(0.3F);
        Look spark = Look.spark(0xFFF6DC, FLAME).life(12, 24).gravity(0.03F);
        for (int i = FxStage.count(6.0); i > 0; i--) {
            Vec3d spot = from.lerp(to, FxStage.random().nextDouble()).add(FxStage.randomDirection().multiply(0.1 * size));
            Vec3d drift = bolt.flight().multiply(0.18).add(FxStage.randomDirection().multiply(0.03));
            fire.spawn(spot, drift);
            if (i % 2 == 0) {
                spark.spawn(spot, drift.add(FxStage.randomDirection().multiply(0.1)));
            }
            if (i % 3 == 0) {
                smoke.spawn(spot, drift.multiply(0.4));
            }
        }
    }

    @Override
    void draw(FxCanvas canvas, BoltFx bolt, Frame frame) {
        double size = bolt.size();
        float strength = frame.strength();
        float now = frame.now();
        canvas.ribbon(FxTexture.WISP, Blend.BODY, frame.trail(), 0.42 * size, Taper.TAIL, FLAME, GOLD, strength * 0.9F, -now * 0.2, 1.6);
        canvas.ribbon(FxTexture.STRAND, Blend.BODY, frame.trail(), 0.2 * size, Taper.TAIL, FLAME, GOLD, strength, 0.0, 2.0);
        canvas.ribbon(FxTexture.WISP, Blend.GLOW, frame.trail(), 0.5 * size, Taper.TAIL, FLAME, FLAME, strength * 0.7F, -now * 0.3, 2.2);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, frame.trail(), 0.1 * size, Taper.TAIL, GOLD, 0xFFFFFF, strength, 0.0, 2.0);
        if (!bolt.flies()) {
            return;
        }
        Vec3d head = frame.head();
        float flicker = Ease.flicker(now * 2.0F, bolt.seed());
        double turn = now * 0.5 + bolt.seed();
        Solids.ball(canvas, Blend.BODY, head, new Vec3d(0.3, 1.0, 0.2).normalize(), 0.3 * size, turn, 0xFFF3DA, 1.0F);
        Solids.ball(canvas, Blend.GLOW, head, new Vec3d(-0.4, 1.0, 0.1).normalize(), 0.42 * size * flicker, -turn * 1.4, FLAME, 0.4F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, head, 1.5 * size * flicker, 0.0, FLAME, 0.9F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, head, 0.95 * size / flicker, now * 0.12, GOLD, 0.95F);
    }
}
