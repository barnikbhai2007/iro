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

/** What the bolts of one spell look like. The same one draws every bolt of its kind. */
abstract class BoltStyle {
    static final double TAU = Math.PI * 2.0;

    /**
     * A bolt as it is in one frame.
     *
     * @param trail    where it was over the last ticks, from the oldest place to where it is now
     * @param now      ticks since it set out
     * @param strength 1 while it flies, and then down to 0 as the trail arrives
     */
    record Frame(Vec3d[] trail, float now, float strength) {
        Vec3d head() {
            return trail[trail.length - 1];
        }

        /** How far along the trail a point of it is, from 1 at its old end to 0 at the bolt. */
        double behind(int point) {
            return 1.0 - (double) point / (trail.length - 1);
        }
    }

    /** How many ticks of its way can still be seen behind it. */
    float trailTicks() {
        return 4.0F;
    }

    abstract void draw(FxCanvas canvas, BoltFx bolt, Frame frame);

    /** Throws off particles along the piece of its way that it covered in this tick. */
    void shed(BoltFx bolt, Vec3d from, Vec3d to) {
        Look spark = Look.spark(bolt.primary(), Ease.deep(bolt.primary())).gravity(0.02F).life(8, 18);
        for (int i = FxStage.count(2.0 * bolt.size()); i > 0; i--) {
            spark.spawn(from.lerp(to, FxStage.random().nextDouble()), bolt.flight().multiply(0.06).add(FxStage.randomDirection().multiply(0.05)));
        }
    }

    static void drawTail(FxCanvas canvas, BoltFx bolt, Frame frame, double halfWidth) {
        int primary = bolt.primary();
        float strength = frame.strength();
        canvas.ribbon(FxTexture.STRAND, Blend.BODY, frame.trail(), halfWidth * 1.3, Taper.TAIL, primary, primary, strength, 0.0, 2.0);
        canvas.ribbon(FxTexture.WISP, Blend.GLOW, frame.trail(), halfWidth * 2.4, Taper.TAIL, primary, primary, strength * 0.5F, -canvas.time() * 0.2, 3.0);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, frame.trail(), halfWidth * 0.45, Taper.TAIL, primary, bolt.secondary(), strength * 0.8F, 0.0, 2.0);
    }

    /** The cut crystal that most bolts are. */
    static void drawCrystal(FxCanvas canvas, BoltFx bolt, Frame frame) {
        double turn = frame.now() * 0.7 + bolt.seed();
        double size = bolt.size();
        int primary = bolt.primary();
        Solids.crystal(canvas, Blend.BODY, frame.head(), bolt.ahead(), 0.3 * size, 0.13 * size, turn, Ease.mix(primary, 0xFFFFFF, 0.35F), 1.0F);
        Solids.crystal(canvas, Blend.GLOW, frame.head(), bolt.ahead(), 0.38 * size, 0.18 * size, -turn, primary, 0.35F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, frame.head(), 0.62 * size, 0.0, primary, 0.85F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, frame.head(), 0.4 * size, frame.now() * 0.25, bolt.secondary(), 0.9F);
    }
}
