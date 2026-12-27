package com.wizardingcraft.client.vfx.effect.bolt;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import net.minecraft.util.math.Vec3d;

/** Unhand: a loose rope's end that lashes about behind. */
final class WhipBolt extends BoltStyle {
    @Override
    void draw(FxCanvas canvas, BoltFx bolt, Frame frame) {
        Basis across = Basis.facing(bolt.flight());
        Vec3d[] trail = frame.trail();
        double reach = 0.3 * bolt.size();
        for (int strand = 0; strand < 2; strand++) {
            Vec3d[] rope = new Vec3d[trail.length];
            for (int i = 0; i < trail.length; i++) {
                double behind = frame.behind(i);
                double wave = Math.sin(behind * 11.0 + frame.now() * 1.9 + strand * Math.PI) * reach * Math.min(1.0, behind * 2.2);
                rope[i] = trail[i].add(across.at(bolt.seed() + frame.now() * 0.25, wave));
            }
            canvas.ribbon(FxTexture.STRAND, Blend.BODY, rope, 0.055, Taper.TAIL, bolt.primary(), bolt.secondary(), frame.strength(), 0.0, 1.0);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, rope, 0.05, Taper.TAIL, bolt.primary(), bolt.primary(), frame.strength() * 0.7F, 0.0, 1.0);
        }
        drawTail(canvas, bolt, frame, 0.12 * bolt.size());
        if (bolt.flies()) {
            drawCrystal(canvas, bolt, frame);
        }
    }
}
