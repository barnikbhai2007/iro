package com.wizardingcraft.client.vfx.effect.bolt;

import com.wizardingcraft.client.vfx.effect.Paths;
import com.wizardingcraft.client.vfx.effect.Solids;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Eclipse Lance: black lightning with an edge of white gold, like the rim of a covered sun. */
final class LanceBolt extends BoltStyle {
    private static final int NIGHT = 0x08050F;
    private static final int DUSK = 0x1B1430;
    private static final int GOLD = 0xFFC861;
    /** Ticks for which it keeps one shape. */
    private static final float FLICKER_TICKS = 2.0F;
    private static final int FORKS = 5;
    private static final double JAG = 0.05;

    @Override
    float trailTicks() {
        return 11.0F;
    }

    @Override
    void shed(BoltFx bolt, Vec3d from, Vec3d to) {
        Look dark = Look.smoke(DUSK).size(0.16, 0.5).alpha(0.75F).life(12, 24).gravity(-0.002F);
        Look ember = Look.spark(0xFFFFFF, GOLD).life(12, 26).gravity(0.012F);
        for (int i = FxStage.count(9.0); i > 0; i--) {
            Vec3d spot = from.lerp(to, FxStage.random().nextDouble());
            (i % 2 == 0 ? dark : ember).spawn(spot, FxStage.randomDirection().multiply(i % 2 == 0 ? 0.03 : 0.16));
        }
    }

    @Override
    void draw(FxCanvas canvas, BoltFx bolt, Frame frame) {
        double size = bolt.size();
        float strength = frame.strength();
        Random random = Random.create((long) (bolt.seed() * 1.0E6F) + (int) (frame.now() / FLICKER_TICKS) * 7919L);
        Vec3d from = frame.trail()[0];
        Vec3d head = frame.head();
        double length = from.distanceTo(head);
        if (length > 0.05) {
            Vec3d[] main = Paths.jagged(random, from, head, Math.min(JAG, 0.9 / length));
            drawLine(canvas, main, 0.13 * size, strength);
            for (int fork = 0; fork < FORKS; fork++) {
                Vec3d start = main[random.nextInt(main.length)];
                Vec3d end = start.add(bolt.ahead().multiply(0.5 + 0.8 * random.nextDouble()))
                        .add(FxStage.randomDirection(random).multiply(0.5 + 0.7 * random.nextDouble()));
                drawLine(canvas, Paths.jagged(random, start, end, 0.14), 0.05 * size, strength * 0.85F);
            }
        }
        if (bolt.flies()) {
            Solids.ball(canvas, Blend.BODY, head, new Vec3d(0.2, 1.0, 0.1).normalize(), 0.26 * size, frame.now(), NIGHT, 1.0F);
            canvas.sprite(FxTexture.RING, Blend.GLOW, head, 0.4 * size, frame.now(), GOLD, 1.0F);
        }
    }

    /** The dark is drawn first and light always goes on top of it, so the light has to keep to the sides. */
    private static void drawLine(FxCanvas canvas, Vec3d[] path, double halfWidth, float strength) {
        canvas.ribbon(FxTexture.PLAIN, Blend.BODY, path, halfWidth * 1.15, Taper.ENDS, DUSK, DUSK, strength * 0.6F, 0.0, 1.0);
        canvas.ribbon(FxTexture.PLAIN, Blend.BODY, path, halfWidth * 0.75, Taper.ENDS, NIGHT, NIGHT, strength, 0.0, 1.0);
        for (int side = -1; side <= 1; side += 2) {
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, Paths.beside(path, canvas.eye(), side * halfWidth * 1.15), halfWidth * 0.42, Taper.ENDS,
                    0xFFFFFF, 0xFFF4D6, strength, 0.0, 1.0);
            canvas.ribbon(FxTexture.WISP, Blend.GLOW, Paths.beside(path, canvas.eye(), side * halfWidth * 2.1), halfWidth * 1.3, Taper.ENDS,
                    GOLD, GOLD, strength * 0.6F, 0.0, 2.0);
        }
    }
}
