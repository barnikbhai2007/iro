package com.wizardingcraft.client.vfx.effect.bolt;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import net.minecraft.util.math.Vec3d;

/** Thresher: a bright sickle that flies with its edge first, leaning over to one side. */
final class CrescentBolt extends BoltStyle {
    private static final double RADIUS = 0.92;
    /** Half the angle that the edge spans. */
    private static final double SPAN = Math.toRadians(84.0);
    private static final int SEGMENTS = 8;
    /** How far the back lies behind the edge in the middle, and how thick the blade is there. */
    private static final double DEPTH = 0.46;
    private static final double THICKNESS = 0.07;
    private static final int ECHOES = 4;

    @Override
    void draw(FxCanvas canvas, BoltFx bolt, Frame frame) {
        double size = bolt.size();
        float strength = frame.strength();
        Vec3d ahead = bolt.ahead();
        Vec3d side = Basis.facing(ahead).at(bolt.tilt(), 1.0);
        Vec3d normal = ahead.crossProduct(side);
        int red = bolt.secondary();
        for (int end = -1; end <= 1; end += 2) {
            Vec3d[] cut = new Vec3d[frame.trail().length];
            Vec3d tip = tipOf(ahead, side, end * SPAN).multiply(size);
            for (int i = 0; i < cut.length; i++) {
                cut[i] = frame.trail()[i].add(tip);
            }
            canvas.ribbon(FxTexture.STRAND, Blend.BODY, cut, 0.05, Taper.TAIL, red, bolt.primary(), strength * 0.8F, 0.0, 2.0);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, cut, 0.06, Taper.TAIL, red, 0xFF5C7A, strength, 0.0, 2.0);
        }
        for (int echo = ECHOES; echo > 0; echo--) {
            float left = strength * (1.0F - echo / (ECHOES + 1.0F));
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, edge(bolt.at(frame.now() - echo * 0.32F), ahead, side, size), 0.09 * size, Taper.ENDS, red, red, left * 0.7F, 0.0, 1.0);
        }
        if (bolt.flies()) {
            drawBlade(canvas, frame.head(), ahead, side, normal, size, bolt.primary());
            Vec3d[] edge = edge(frame.head(), ahead, side, size);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, edge, 0.17 * size, Taper.ENDS, red, red, 1.0F, 0.0, 1.0);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, edge, 0.06 * size, Taper.ENDS, 0xFFFFFF, 0xFFFFFF, 1.0F, 0.0, 1.0);
            canvas.quad(FxTexture.CRESCENT, Blend.GLOW, 0, frame.head(), ahead.multiply(1.12 * size), side.multiply(1.12 * size), 0xFF3F62, 0.6F);
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, frame.head().add(ahead.multiply(0.7 * size)), 0.8 * size, 0.0, 0xFF3F62, 0.55F);
        }
    }

    private static Vec3d tipOf(Vec3d ahead, Vec3d side, double angle) {
        return ahead.multiply(Math.cos(angle) * RADIUS).add(side.multiply(Math.sin(angle) * RADIUS));
    }

    private static Vec3d[] edge(Vec3d middle, Vec3d ahead, Vec3d side, double size) {
        Vec3d[] edge = new Vec3d[SEGMENTS * 2 + 1];
        for (int i = 0; i < edge.length; i++) {
            edge[i] = middle.add(tipOf(ahead, side, SPAN * (2.0 * i / (edge.length - 1) - 1.0)).multiply(size));
        }
        return edge;
    }

    /** Four facets for each piece: from the edge up to the ridge and down to the back, above and below. */
    private static void drawBlade(FxCanvas canvas, Vec3d middle, Vec3d ahead, Vec3d side, Vec3d normal, double size, int rgb) {
        int steel = Ease.mix(rgb, 0xFFFFFF, 0.3F);
        for (int i = 0; i < SEGMENTS; i++) {
            Vec3d[] near = slice(middle, ahead, side, normal, size, 2.0 * i / SEGMENTS - 1.0);
            Vec3d[] far = slice(middle, ahead, side, normal, size, 2.0 * (i + 1) / SEGMENTS - 1.0);
            for (int k = 0; k < near.length; k++) {
                int next = (k + 1) % near.length;
                canvas.facet(Blend.BODY, near[k], near[next], far[next], far[k], k == 0 || k == 3 ? 0xFFFFFF : steel, 1.0F);
            }
        }
    }

    /** Edge, upper ridge, back and lower ridge at one place along the blade, from -1 to 1. */
    private static Vec3d[] slice(Vec3d middle, Vec3d ahead, Vec3d side, Vec3d normal, double size, double along) {
        double full = Math.cos(along * Math.PI / 2.0);
        Vec3d edge = middle.add(tipOf(ahead, side, SPAN * along).multiply(size));
        Vec3d back = edge.subtract(ahead.multiply(DEPTH * full * size));
        Vec3d ridge = edge.lerp(back, 0.4);
        Vec3d rise = normal.multiply(THICKNESS * full * size);
        return new Vec3d[] {edge, ridge.add(rise), back, ridge.subtract(rise)};
    }
}
