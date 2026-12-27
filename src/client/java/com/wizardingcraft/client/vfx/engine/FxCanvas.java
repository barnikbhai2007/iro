package com.wizardingcraft.client.vfx.engine;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/**
 * What effects draw on: sprites, ribbons and discs, all given in world coordinates.
 *
 * <p>Everything drawn in a frame is collected by texture and sent in as few draw calls as possible,
 * bodies first and glows on top.
 */
public final class FxCanvas {
    private static final FxTexture[] TEXTURES = FxTexture.values();
    private static final int CONE_PIECES = 10;
    private static final int INITIAL_BYTES = 1 << 14;
    /** Sprites closer than this fade out, so a flash at your own wand tip does not fill the screen. */
    private static final double NEAR_FADE = 1.2;
    /** The same for big glows, as a share of their own size. */
    private static final double GLARE_FADE = 0.8;
    /** Streaks are long, and look enormous when they pass right by. */
    private static final double STREAK_FADE = 3.0;
    private static final float DAY_GLOW_LOSS = 0.5F;
    private static final int WEDGES = 48;
    private static final Vec3d LIGHT_FROM = new Vec3d(0.35, 0.85, 0.4).normalize();
    /** Wedges over which the front of a swept disc fades in. */
    private static final float SOFT_WEDGES = 3.0F;
    private static final double RIM_REACH = 1.0 / Math.cos(Math.PI / WEDGES);
    /** The bands of a hoop from the front inward: where they begin and end within its trail, and how bright they are. */
    private static final double[] HOOP_EDGES = {0.0, 0.2, 0.55, 1.0};
    private static final float[] HOOP_ALPHAS = {1.0F, 0.42F, 0.16F};

    private final BufferAllocator[] allocators = new BufferAllocator[TEXTURES.length * Blend.values().length];
    private final BufferBuilder[] open = new BufferBuilder[allocators.length];
    private Vec3d eye = Vec3d.ZERO;
    private Vec3d right = Vec3d.ZERO;
    private Vec3d up = Vec3d.ZERO;
    private float tickDelta;
    private float time;
    private float glowStrength = 1.0F;

    /** @param daylight how bright it is around the camera, 0 to 1 */
    void begin(Camera camera, float tickDelta, float time, float daylight) {
        // Added light washes out to white against a bright sky, so by day the colour has to carry more.
        this.glowStrength = 1.0F - DAY_GLOW_LOSS * daylight;
        this.eye = camera.getPos();
        this.right = new Vec3d(camera.getDiagonalPlane()).negate();
        this.up = new Vec3d(camera.getVerticalPlane());
        this.tickDelta = tickDelta;
        this.time = time;
    }

    void finish() {
        for (int i = 0; i < open.length; i++) {
            BufferBuilder buffer = open[i];
            open[i] = null;
            BuiltBuffer built = buffer == null ? null : buffer.endNullable();
            if (built == null) {
                continue;
            }
            RenderLayer layer = layer(i);
            if (layer.isTranslucent()) {
                built.sortQuads(allocators[i], RenderSystem.getVertexSorting());
            }
            layer.draw(built);
        }
    }

    public float tickDelta() {
        return tickDelta;
    }

    /** Ticks since the game started, with fractions, for steady motion that no effect owns. */
    public float time() {
        return time;
    }

    public Vec3d eye() {
        return eye;
    }

    /** A square that faces the camera. */
    public void sprite(FxTexture texture, Blend blend, int frame, Vec3d pos, double halfSize, double angle, int rgb, float alpha) {
        double near = blend == Blend.GLOW ? Math.max(NEAR_FADE, halfSize * GLARE_FADE) : NEAR_FADE;
        float visible = alpha * (float) Math.min(1.0, pos.distanceTo(eye) / near);
        double c = Math.cos(angle) * halfSize;
        double s = Math.sin(angle) * halfSize;
        quad(texture, blend, frame, pos,
                new Vec3d(right.x * c + up.x * s, right.y * c + up.y * s, right.z * c + up.z * s),
                new Vec3d(up.x * c - right.x * s, up.y * c - right.y * s, up.z * c - right.z * s), rgb, visible);
    }

    public void sprite(FxTexture texture, Blend blend, Vec3d pos, double halfSize, double angle, int rgb, float alpha) {
        sprite(texture, blend, 0, pos, halfSize, angle, rgb, alpha);
    }

    /** A sprite brought towards the camera without looking bigger, so a wall does not slice it in half. */
    public void sprite(FxTexture texture, Blend blend, Vec3d pos, double halfSize, double angle, int rgb, float alpha, double pull) {
        Vec3d toEye = eye.subtract(pos);
        double distance = toEye.length();
        double moved = Math.min(pull, distance * 0.5);
        if (moved <= 0.0) {
            return;
        }
        sprite(texture, blend, 0, pos.add(toEye.multiply(moved / distance)), halfSize * (distance - moved) / distance, angle, rgb, alpha);
    }

    /** A square lying across the given direction. */
    public void disc(FxTexture texture, Blend blend, Vec3d center, Vec3d normal, double radius, double angle, int rgb, float alpha) {
        Basis basis = Basis.facing(normal);
        quad(texture, blend, 0, center, basis.at(angle, radius), basis.at(angle + Math.PI / 2.0, radius), rgb, alpha);
    }

    /** A sprite stretched from tail to head, turned to face the camera around its length. */
    public void streak(FxTexture texture, Blend blend, Vec3d tail, Vec3d head, double halfWidth, int rgb, float alpha) {
        Vec3d along = head.subtract(tail);
        Vec3d side = along.crossProduct(eye.subtract(head));
        double length = side.length();
        if (length > 1.0E-7) {
            double near = Math.min(1.0, Math.min(tail.distanceTo(eye), head.distanceTo(eye)) / STREAK_FADE);
            quad(texture, blend, 0, tail.add(along.multiply(0.5)), along.multiply(0.5), side.multiply(halfWidth / length), rgb,
                    alpha * (float) (near * near));
        }
    }

    /**
     * A disc that is written into place, starting at angle zero and going round.
     *
     * @param drawn share of the circle that is there already, 0 to 1
     */
    public void sweptDisc(FxTexture texture, Blend blend, Vec3d center, Basis plane, double radius, double angle, float drawn,
                          int rgb, float alpha) {
        if (alpha <= 0.0F || drawn <= 0.0F) {
            return;
        }
        VertexConsumer out = buffer(texture, blend);
        double wedge = Math.PI * 2.0 / WEDGES;
        for (int i = 0; i < WEDGES; i++) {
            float written = drawn * (WEDGES + SOFT_WEDGES) - i;
            if (written <= 0.0F) {
                break;
            }
            int color = argb(blend, rgb, alpha * Math.min(1.0F, written / SOFT_WEDGES));
            rim(out, center, plane, 0.0, 0.0, angle, color);
            rim(out, center, plane, wedge * i, radius, angle, color);
            rim(out, center, plane, wedge * (i + 0.5), radius, angle, color);
            rim(out, center, plane, wedge * (i + 1), radius, angle, color);
        }
    }

    private void rim(VertexConsumer out, Vec3d center, Basis plane, double at, double radius, double angle, int color) {
        // Reaching out to the corners of the square keeps the picture's glow from being clipped.
        double reach = radius == 0.0 ? 0.0 : RIM_REACH;
        Vec3d offset = plane.at(at + angle, radius * reach);
        vertex(out, center.x + offset.x, center.y + offset.y, center.z + offset.z,
                (float) (0.5 + 0.5 * reach * Math.cos(at)), (float) (0.5 - 0.5 * reach * Math.sin(at)), color);
    }

    /**
     * A ring with a bright front and two fainter bands behind it. It is made of flat pieces, so it stays sharp at
     * any size.
     *
     * @param trail how far the bands reach inward, as a share of the radius
     */
    public void hoop(Blend blend, Vec3d center, Basis plane, double radius, double trail, int rgb, float alpha) {
        hoop(blend, radius, trail, rgb, alpha, (angle, reach) -> center.add(plane.at(angle, reach)));
    }

    /** The same, lying on the ground and following every step. */
    public void hoop(GroundPatch ground, Blend blend, double radius, double trail, int rgb, float alpha) {
        Vec3d center = ground.center();
        hoop(blend, radius, trail, rgb, alpha, (angle, reach) ->
                ground.settle(new Vec3d(center.x + Math.cos(angle) * reach, center.y, center.z + Math.sin(angle) * reach)));
    }

    private void hoop(Blend blend, double radius, double trail, int rgb, float alpha, Outline outline) {
        for (int band = 0; band < HOOP_ALPHAS.length; band++) {
            int color = argb(blend, rgb, alpha * HOOP_ALPHAS[band]);
            if (color >>> 24 == 0) {
                continue;
            }
            VertexConsumer out = buffer(FxTexture.PLAIN, blend);
            double outer = radius * (1.0 - trail * HOOP_EDGES[band]);
            double inner = radius * (1.0 - trail * HOOP_EDGES[band + 1]);
            Vec3d lastOuter = outline.at(0.0, outer);
            Vec3d lastInner = outline.at(0.0, inner);
            for (int i = 1; i <= WEDGES; i++) {
                double angle = Math.PI * 2.0 * i / WEDGES;
                Vec3d nextOuter = outline.at(angle, outer);
                Vec3d nextInner = outline.at(angle, inner);
                if (lastOuter != null && lastInner != null && nextOuter != null && nextInner != null) {
                    vertex(out, lastOuter.x, lastOuter.y, lastOuter.z, 0.0F, 0.0F, color);
                    vertex(out, lastInner.x, lastInner.y, lastInner.z, 0.0F, 1.0F, color);
                    vertex(out, nextInner.x, nextInner.y, nextInner.z, 1.0F, 1.0F, color);
                    vertex(out, nextOuter.x, nextOuter.y, nextOuter.z, 1.0F, 0.0F, color);
                }
                lastOuter = nextOuter;
                lastInner = nextInner;
            }
        }
    }

    /** Where a ring runs. Null where there is nothing for it to lie on. */
    private interface Outline {
        @Nullable Vec3d at(double angle, double radius);
    }

    /** A picture projected straight down onto the ground, following steps and slopes. */
    public void decal(GroundPatch ground, FxTexture texture, Blend blend, double radius, double angle, int rgb, float alpha) {
        int color = argb(blend, rgb, alpha);
        if (color >>> 24 == 0 || radius <= 0.0) {
            return;
        }
        VertexConsumer out = buffer(texture, blend);
        Vec3d center = ground.center();
        double cos = Math.cos(angle) * 0.5 / radius;
        double sin = Math.sin(angle) * 0.5 / radius;
        for (GroundPatch.Tile tile : ground.tiles()) {
            double x = tile.x() - center.x;
            double z = tile.z() - center.z;
            if (nearest(x) * nearest(x) + nearest(z) * nearest(z) > radius * radius) {
                continue;
            }
            for (int corner = 0; corner < 4; corner++) {
                double dx = x + (corner == 2 || corner == 3 ? 1.0 : 0.0);
                double dz = z + (corner == 1 || corner == 2 ? 1.0 : 0.0);
                vertex(out, center.x + dx, tile.y(), center.z + dz, (float) (0.5 + dx * cos + dz * sin),
                        (float) (0.5 + dz * cos - dx * sin), color);
            }
        }
    }

    /**
     * A standing ring of light that fades towards the top.
     *
     * @param repeats how many times the picture goes round
     */
    public void curtain(Vec3d base, double bottomRadius, double topRadius, double height, double scroll, int repeats,
                        int bottomRgb, int topRgb, float alpha) {
        int low = argb(Blend.GLOW, bottomRgb, alpha);
        int high = argb(Blend.GLOW, topRgb, alpha);
        if (low >>> 24 == 0 || height <= 0.0) {
            return;
        }
        VertexConsumer out = buffer(FxTexture.CURTAIN, Blend.GLOW);
        double lastCos = 1.0;
        double lastSin = 0.0;
        for (int i = 1; i <= WEDGES; i++) {
            double angle = Math.PI * 2.0 * i / WEDGES;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            float u0 = (float) (scroll + (double) (i - 1) / WEDGES * repeats);
            float u1 = (float) (scroll + (double) i / WEDGES * repeats);
            vertex(out, base.x + lastCos * topRadius, base.y + height, base.z + lastSin * topRadius, u0, 0.0F, high);
            vertex(out, base.x + lastCos * bottomRadius, base.y, base.z + lastSin * bottomRadius, u0, 1.0F, low);
            vertex(out, base.x + cos * bottomRadius, base.y, base.z + sin * bottomRadius, u1, 1.0F, low);
            vertex(out, base.x + cos * topRadius, base.y + height, base.z + sin * topRadius, u1, 0.0F, high);
            lastCos = cos;
            lastSin = sin;
        }
    }

    /** Distance from zero to the nearest part of the unit stretch that starts at {@code start}. */
    private static double nearest(double start) {
        return start > 0.0 ? start : Math.min(0.0, start + 1.0);
    }

    /**
     * A strip along a path that always turns its face to the camera.
     *
     * @param scroll          how far the picture has slid along the strip, in repeats
     * @param blocksPerRepeat length of one repeat of the picture
     */
    public void ribbon(FxTexture texture, Blend blend, Vec3d[] path, double halfWidth, Taper taper, int startRgb, int endRgb,
                       float alpha, double scroll, double blocksPerRepeat) {
        if (path.length < 2 || alpha <= 0.0F) {
            return;
        }
        VertexConsumer out = buffer(texture, blend);
        double travelled = scroll - Math.floor(scroll);
        Vec3d side = right;
        Vec3d lastOffset = Vec3d.ZERO;
        float lastV = 0.0F;
        int lastColor = 0;
        for (int i = 0; i < path.length; i++) {
            Vec3d point = path[i];
            Vec3d along = path[Math.min(i + 1, path.length - 1)].subtract(path[Math.max(i - 1, 0)]);
            Vec3d turned = along.crossProduct(eye.subtract(point));
            double length = turned.length();
            if (length > 1.0E-7) {
                side = turned.multiply(1.0 / length);
            }
            float t = (float) i / (path.length - 1);
            float amount = taper.at(t);
            Vec3d offset = side.multiply(halfWidth * amount);
            int color = argb(blend, ColorHelper.Argb.lerp(t, startRgb, endRgb), alpha * amount);
            if (i > 0) {
                Vec3d before = path[i - 1];
                travelled += before.distanceTo(point) / blocksPerRepeat;
                float v = (float) travelled;
                vertex(out, before.x - lastOffset.x, before.y - lastOffset.y, before.z - lastOffset.z, 0.0F, lastV, lastColor);
                vertex(out, before.x + lastOffset.x, before.y + lastOffset.y, before.z + lastOffset.z, 1.0F, lastV, lastColor);
                vertex(out, point.x + offset.x, point.y + offset.y, point.z + offset.z, 1.0F, v, color);
                vertex(out, point.x - offset.x, point.y - offset.y, point.z - offset.z, 0.0F, v, color);
                lastV = v;
            } else {
                lastV = (float) travelled;
            }
            lastOffset = offset;
            lastColor = color;
        }
    }

    /** One picture on a parallelogram, given its middle and the ways to its right and top edges. */
    public void quad(FxTexture texture, Blend blend, int frame, Vec3d middle, Vec3d toRight, Vec3d toTop, int rgb, float alpha) {
        int color = argb(blend, rgb, alpha);
        if (color >>> 24 == 0) {
            return;
        }
        float left = texture.left(frame);
        float top = texture.top(frame);
        float farRight = left + texture.frameWidth();
        float bottom = top + texture.frameHeight();
        VertexConsumer out = buffer(texture, blend);
        vertex(out, middle.x - toRight.x + toTop.x, middle.y - toRight.y + toTop.y, middle.z - toRight.z + toTop.z, left, top, color);
        vertex(out, middle.x - toRight.x - toTop.x, middle.y - toRight.y - toTop.y, middle.z - toRight.z - toTop.z, left, bottom, color);
        vertex(out, middle.x + toRight.x - toTop.x, middle.y + toRight.y - toTop.y, middle.z + toRight.z - toTop.z, farRight, bottom, color);
        vertex(out, middle.x + toRight.x + toTop.x, middle.y + toRight.y + toTop.y, middle.z + toRight.z + toTop.z, farRight, top, color);
    }

    /**
     * A flat four-sided face of something solid, lit from above like the rest of the world. Low-poly shapes
     * are made of these. For a triangle, repeat the last corner.
     */
    public void facet(Blend blend, Vec3d a, Vec3d b, Vec3d c, Vec3d d, int rgb, float alpha) {
        Vec3d normal = b.subtract(a).crossProduct(c.subtract(a));
        double length = normal.length();
        if (length < 1.0E-9 || alpha <= 0.0F) {
            return;
        }
        // Light through glass and magic is the same from both sides, so the face that is seen counts.
        double facing = normal.dotProduct(eye.subtract(a)) < 0.0 ? -1.0 : 1.0;
        double lit = normal.dotProduct(LIGHT_FROM) / length * facing;
        int shaded = shade(rgb, (float) (0.8 + 0.2 * lit));
        VertexConsumer out = buffer(FxTexture.PLAIN, blend);
        int color = argb(blend, shaded, alpha);
        vertex(out, a.x, a.y, a.z, 0.0F, 0.0F, color);
        vertex(out, b.x, b.y, b.z, 0.0F, 1.0F, color);
        vertex(out, c.x, c.y, c.z, 1.0F, 1.0F, color);
        vertex(out, d.x, d.y, d.z, 1.0F, 0.0F, color);
    }

    private static int shade(int rgb, float brightness) {
        int r = Math.min(255, Math.round((rgb >> 16 & 0xFF) * brightness));
        int g = Math.min(255, Math.round((rgb >> 8 & 0xFF) * brightness));
        int b = Math.min(255, Math.round((rgb & 0xFF) * brightness));
        return r << 16 | g << 8 | b;
    }

    /** A thin bright line, for the edges of cut glass. */
    public void line(Vec3d from, Vec3d to, double halfWidth, int rgb, float alpha) {
        Vec3d along = to.subtract(from);
        Vec3d side = along.crossProduct(eye.subtract(from));
        double length = side.length();
        if (length > 1.0E-7) {
            quad(FxTexture.PLAIN, Blend.GLOW, 0, from.add(along.multiply(0.5)), along.multiply(0.5), side.multiply(halfWidth / length), rgb, alpha);
        }
    }

    /** For shapes this class has no method for. Pass exactly four per quad. */
    /** Light that spreads out as it goes, and gets lost on the way. */
    public void lightCone(Vec3d from, Vec3d to, double startHalfWidth, double endHalfWidth, int rgb, float alpha) {
        Vec3d along = to.subtract(from);
        for (int i = 0; i < CONE_PIECES; i++) {
            double near = (double) i * i / (CONE_PIECES * CONE_PIECES);
            double far = (double) (i + 1) * (i + 1) / (CONE_PIECES * CONE_PIECES);
            conePiece(from.add(along.multiply(near)), along, MathHelper.lerp(near, startHalfWidth, endHalfWidth), rgb, fade(near) * alpha, false);
            conePiece(from.add(along.multiply(far)), along, MathHelper.lerp(far, startHalfWidth, endHalfWidth), rgb, fade(far) * alpha, true);
        }
    }

    private static float fade(double way) {
        return (float) ((1.0 - way) * (1.0 - way));
    }

    /** One end of a piece: two corners, in the order that a quad needs. */
    private void conePiece(Vec3d middle, Vec3d along, double halfWidth, int rgb, float alpha, boolean end) {
        Vec3d side = along.crossProduct(eye.subtract(middle)).normalize().multiply(end ? -halfWidth : halfWidth);
        vertex(FxTexture.GLOW, Blend.GLOW, middle.add(side), end ? 0.0F : 1.0F, 0.5F, rgb, alpha);
        vertex(FxTexture.GLOW, Blend.GLOW, middle.subtract(side), end ? 1.0F : 0.0F, 0.5F, rgb, alpha);
    }

    public void vertex(FxTexture texture, Blend blend, Vec3d pos, float u, float v, int rgb, float alpha) {
        vertex(buffer(texture, blend), pos.x, pos.y, pos.z, u, v, argb(blend, rgb, alpha));
    }

    private void vertex(VertexConsumer out, double x, double y, double z, float u, float v, int color) {
        out.vertex((float) (x - eye.x), (float) (y - eye.y), (float) (z - eye.z))
                .color(color)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(0.0F, 1.0F, 0.0F);
    }

    private VertexConsumer buffer(FxTexture texture, Blend blend) {
        int i = blend.ordinal() * TEXTURES.length + texture.ordinal();
        if (open[i] == null) {
            if (allocators[i] == null) {
                allocators[i] = new BufferAllocator(INITIAL_BYTES);
            }
            RenderLayer layer = layer(i);
            open[i] = new BufferBuilder(allocators[i], layer.getDrawMode(), layer.getVertexFormat());
        }
        return open[i];
    }

    private static RenderLayer layer(int index) {
        return TEXTURES[index % TEXTURES.length].layer(Blend.values()[index / TEXTURES.length]);
    }

    private int argb(Blend blend, int rgb, float alpha) {
        float strength = blend == Blend.GLOW ? alpha * glowStrength : alpha;
        return MathHelper.clamp(Math.round(strength * 255.0F), 0, 255) << 24 | rgb & 0xFFFFFF;
    }
}
