package com.wizardingcraft.client.vfx.effect.bolt;

import com.wizardingcraft.client.vfx.effect.Solids;
import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import net.minecraft.util.math.Vec3d;

/** Stonestill: bands of runes round the bolt, and two strands that wind about its way. */
final class RuneBolt extends BoltStyle {
    @Override
    void draw(FxCanvas canvas, BoltFx bolt, Frame frame) {
        Basis across = Basis.facing(bolt.flight());
        double size = bolt.size();
        Vec3d[] trail = frame.trail();
        for (int strand = 0; strand < 2; strand++) {
            Vec3d[] coil = new Vec3d[trail.length];
            for (int i = 0; i < trail.length; i++) {
                coil[i] = trail[i].add(across.at(strand * Math.PI + frame.behind(i) * TAU * 2.2 - frame.now() * 0.9, 0.24 * size));
            }
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, coil, 0.05, Taper.TAIL, bolt.secondary(), bolt.secondary(), frame.strength() * 0.9F, 0.0, 1.0);
        }
        drawTail(canvas, bolt, frame, 0.1 * size);
        if (bolt.flies()) {
            for (int band = 0; band < 3; band++) {
                Solids.runeBand(canvas, bolt.at(frame.now() - band * 0.14F), bolt.ahead(), (0.34 - 0.07 * band) * size, 0.07 * size, 10,
                        frame.now() * (band % 2 == 0 ? 0.3 : -0.4), 1.0F, bolt.primary(), 0.75F, bolt.secondary(), 1.0F);
            }
            drawCrystal(canvas, bolt, frame);
        }
    }
}
