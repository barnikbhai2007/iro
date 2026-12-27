package com.wizardingcraft.client.vfx.effect.bolt;

import com.wizardingcraft.client.vfx.effect.Solids;
import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import net.minecraft.util.math.Vec3d;

/** Rimebind: a splinter of clear ice with smaller ones wheeling round it, and snow in its wake. */
final class FrostBolt extends BoltStyle {
    private static final int SPLINTERS = 4;
    private static final int ICE = 0x5FC4FF;

    @Override
    void shed(BoltFx bolt, Vec3d from, Vec3d to) {
        Look flake = Look.of(Shape.SNOWFLAKE, Blend.GLOW).colors(bolt.secondary(), bolt.primary()).size(0.1, 0.05).gravity(0.004F).drag(0.88F)
                .life(14, 30).spin(0.12F);
        Look mist = Look.smoke(0xCDEEFF).size(0.14, 0.46).alpha(0.4F).life(12, 22).gravity(0.003F);
        for (int i = FxStage.count(4.0); i > 0; i--) {
            Vec3d spot = from.lerp(to, FxStage.random().nextDouble());
            flake.spawn(spot, bolt.flight().multiply(0.1).add(FxStage.randomDirection().multiply(0.07)));
            if (i % 2 == 0) {
                mist.spawn(spot, bolt.flight().multiply(0.06).add(FxStage.randomDirection().multiply(0.02)));
            }
        }
    }

    @Override
    void draw(FxCanvas canvas, BoltFx bolt, Frame frame) {
        double size = bolt.size();
        float strength = frame.strength();
        float now = frame.now();
        Basis across = Basis.facing(bolt.flight());
        Vec3d[] trail = frame.trail();
        for (int strand = 0; strand < 3; strand++) {
            Vec3d[] coil = new Vec3d[trail.length];
            for (int i = 0; i < trail.length; i++) {
                double behind = frame.behind(i);
                coil[i] = trail[i].add(across.at(strand * TAU / 3.0 + behind * TAU * 1.3 - now * 0.5, (0.12 + 0.2 * behind) * size));
            }
            canvas.ribbon(FxTexture.STRAND, Blend.BODY, coil, 0.05, Taper.TAIL, ICE, bolt.primary(), strength * 0.9F, 0.0, 1.0);
        }
        canvas.ribbon(FxTexture.WISP, Blend.GLOW, trail, 0.34 * size, Taper.TAIL, ICE, bolt.primary(), strength * 0.6F, -now * 0.2, 2.2);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, trail, 0.07 * size, Taper.TAIL, bolt.primary(), bolt.secondary(), strength, 0.0, 2.0);
        if (!bolt.flies()) {
            return;
        }
        Vec3d head = frame.head();
        double turn = now * 0.35 + bolt.seed();
        Solids.crystal(canvas, Blend.BODY, head, bolt.ahead(), 0.46 * size, 0.15 * size, turn, 0xD9F4FF, 0.95F);
        Solids.crystal(canvas, Blend.GLOW, head, bolt.ahead(), 0.54 * size, 0.2 * size, -turn, ICE, 0.35F);
        for (int i = 0; i < SPLINTERS; i++) {
            Vec3d beside = across.at(i * TAU / SPLINTERS - now * 0.6, 0.3 * size);
            Solids.crystal(canvas, Blend.BODY, head.add(beside).subtract(bolt.ahead().multiply(0.18 * size)), bolt.ahead().add(beside.multiply(-0.5)).normalize(),
                    0.17 * size, 0.06 * size, turn, bolt.primary(), 0.95F);
        }
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, head, 0.85 * size, 0.0, ICE, 0.85F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, head, 0.5 * size, now * 0.1, bolt.secondary(), 0.9F);
    }
}
