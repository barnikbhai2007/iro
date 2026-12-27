package com.wizardingcraft.client.vfx.effect.bolt;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Bellstrike: rings of sound that hang in the air it passed through. */
final class BellBolt extends BoltStyle {
    private static final double RING_SPACING = 2.0;
    private static final float RING_TICKS = 9.0F;

    @Override
    float trailTicks() {
        return 5.0F;
    }

    @Override
    void draw(FxCanvas canvas, BoltFx bolt, Frame frame) {
        float now = frame.now();
        float apart = (float) (RING_SPACING / Math.max(0.1, bolt.flight().length()));
        for (int ring = Math.max(1, MathHelper.ceil((now - RING_TICKS) / apart)); ring * apart < bolt.flownBy(now); ring++) {
            float since = (now - ring * apart) / RING_TICKS;
            Vec3d along = bolt.at(ring * apart + 0.1F).subtract(bolt.at(ring * apart - 0.1F));
            double radius = (0.22 + 0.75 * Ease.out(since)) * bolt.size();
            float left = 1.0F - since;
            canvas.disc(FxTexture.RING, Blend.BODY, bolt.at(ring * apart), along, radius, ring, bolt.primary(), left * 0.65F);
            canvas.disc(FxTexture.RING, Blend.GLOW, bolt.at(ring * apart), along, radius, ring, bolt.secondary(), left * 0.9F);
        }
        drawTail(canvas, bolt, frame, 0.2 * bolt.size());
        if (bolt.flies()) {
            drawCrystal(canvas, bolt, frame);
        }
    }
}
