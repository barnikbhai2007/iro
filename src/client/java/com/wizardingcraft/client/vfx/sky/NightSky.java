package com.wizardingcraft.client.vfx.sky;

import com.mojang.blaze3d.systems.RenderSystem;
import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.client.vfx.engine.Ease;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.function.Consumer;

/** A night of squares, like everything else here: bright stars, a river of light from one horizon to the other, and now and then a falling star. */
public final class NightSky {
    /** Shader packs paint over a sky that has no texture, and leave one that has. */
    private static final Identifier WHITE = WizardingCraft.id("textures/fx/plain.png");
    private static final float FAR = 100.0F;
    private static final long SEED = 20_808L;

    /** The river of light, as it stands at midnight: its highest point, and where it meets the horizon. */
    private static final Vector3f TOP = new Vector3f(0.30F, -0.906F, -0.30F).normalize();
    private static final Vector3f END = new Vector3f(0.707F, 0.0F, 0.707F).normalize();
    private static final Vector3f ASIDE = new Vector3f(TOP).cross(END).normalize();
    /** So wide are its squares, in degrees. The sun and the moon are made of squares of about this size, too. */
    private static final float SQUARE = 1.0F;
    private static final int HALF_WIDTH = 17;
    private static final int[] RIVER = {0x26357F, 0x3E4BB4, 0x6E63D6, 0xAE86EA, 0xFFD3B8};

    private static final int GROUPS = 3;
    private static final int STARS_IN_GROUP = 260;
    private static final int[] STARLIGHT = {0xFFFFFF, 0xFFFFFF, 0xCFE0FF, 0xA9C8FF, 0xFFE9B0, 0xFFD0A8};

    private static final int FALLS_FOR = 16;
    private static final float TAIL = 0.24F;

    private static @Nullable VertexBuffer river;
    private static final VertexBuffer[] STARS = new VertexBuffer[GROUPS];

    private static final Random RANDOM = Random.create();
    private static final Vector3f FROM = new Vector3f();
    private static final Vector3f TOWARDS = new Vector3f();
    private static int falling = FALLS_FOR;
    private static int untilNext = 60;
    private static int age;

    private NightSky() {
    }

    static void tick(ClientWorld world, float brightness) {
        age++;
        if (falling < FALLS_FOR) {
            falling++;
        } else if (brightness > 0.5F && --untilNext <= 0) {
            untilNext = MathHelper.nextInt(RANDOM, 50, 190);
            falling = 0;
            // Somewhere over the horizon, and down from there.
            direction(RANDOM, FROM);
            FROM.y = -0.35F - 0.6F * RANDOM.nextFloat();
            FROM.normalize();
            direction(RANDOM, TOWARDS);
            TOWARDS.y = Math.abs(TOWARDS.y) * 0.6F;
            TOWARDS.sub(new Vector3f(FROM).mul(FROM.dot(TOWARDS))).normalize();
        }
    }

    static void reset() {
        falling = FALLS_FOR;
        untilNext = 60;
    }

    /** @param sky turned with the hour, and with the moon at -y */
    public static void render(Matrix4f sky, Matrix4f projection, ClientWorld world, float tickDelta) {
        float brightness = SkyLook.stars(world, tickDelta);
        if (brightness < 0.01F) {
            return;
        }
        if (river == null) {
            river = store(NightSky::paintRiver);
            for (int group = 0; group < GROUPS; group++) {
                Random random = Random.create(SEED + group);
                STARS[group] = store(buffer -> paintStars(buffer, random));
            }
        }
        RenderSystem.setShaderTexture(0, WHITE);
        draw(river, sky, projection, brightness);
        for (int group = 0; group < GROUPS; group++) {
            float twinkle = 0.8F + 0.2F * MathHelper.sin((age + tickDelta) * (0.05F + 0.021F * group) + 2.1F * group);
            draw(STARS[group], sky, projection, brightness * twinkle);
        }
        if (falling < FALLS_FOR) {
            drawFalling(sky, (falling + tickDelta) / FALLS_FOR, brightness);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static VertexBuffer store(Consumer<BufferBuilder> painter) {
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        painter.accept(buffer);
        VertexBuffer stored = new VertexBuffer(VertexBuffer.Usage.STATIC);
        stored.bind();
        stored.upload(buffer.end());
        VertexBuffer.unbind();
        return stored;
    }

    private static void draw(VertexBuffer stored, Matrix4f sky, Matrix4f projection, float brightness) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, brightness);
        stored.bind();
        stored.draw(sky, projection, GameRenderer.getPositionTexColorProgram());
        VertexBuffer.unbind();
    }

    private static void paintRiver(BufferBuilder buffer) {
        int around = Math.round(360.0F / SQUARE);
        for (int along = 0; along < around; along++) {
            for (int across = -HALF_WIDTH; across <= HALF_WIDTH; across++) {
                float glow = glow(along, across);
                if (glow < 0.12F) {
                    continue;
                }
                // Few steps between dark and bright, as in every other picture of the game.
                int step = Math.min(RIVER.length - 1, (int) (glow * RIVER.length));
                int alpha = 34 + 26 * step;
                for (int corner = 0; corner < 4; corner++) {
                    float left = (along + (corner == 1 || corner == 2 ? 1 : 0)) * SQUARE * MathHelper.RADIANS_PER_DEGREE;
                    float up = (across + (corner >= 2 ? -0.5F : 0.5F)) * SQUARE * MathHelper.RADIANS_PER_DEGREE;
                    Vector3f at = new Vector3f(TOP).mul(MathHelper.cos(left)).add(new Vector3f(END).mul(MathHelper.sin(left))).mul(MathHelper.cos(up))
                            .add(new Vector3f(ASIDE).mul(MathHelper.sin(up))).mul(FAR);
                    buffer.vertex(at.x, at.y, at.z).texture(0.5F, 0.5F).color(alpha << 24 | RIVER[step]);
                }
            }
        }
    }

    /** How bright a square of the river is: brightest in the middle, with clouds of dust in front of it. */
    private static float glow(int along, int across) {
        float bend = across + 3.0F * MathHelper.sin(along * 0.052F) + 2.0F * MathHelper.sin(along * 0.021F + 1.0F);
        float body = (float) Math.exp(-bend * bend / 52.0F);
        float clouds = 0.6F * noise(along * 0.11F, across * 0.2F, 11) + 0.4F * noise(along * 0.27F, across * 0.45F, 29);
        float lane = bend - 1.5F + 2.0F * (noise(along * 0.09F, 0.0F, 53) - 0.5F);
        float dust = (float) Math.exp(-lane * lane / 3.2F) * Ease.smooth(0.35F, 0.6F, noise(along * 0.07F, across * 0.12F, 71));
        float grain = 0.18F * (noise(along * 0.9F, across * 0.9F, 97) - 0.5F);
        return Ease.clamp(body * (0.35F + 1.05F * clouds) * (1.0F - 0.75F * dust) + grain * body);
    }

    private static float noise(float x, float y, int seed) {
        int left = MathHelper.floor(x);
        int low = MathHelper.floor(y);
        float across = Ease.smooth(0.0F, 1.0F, x - left);
        float up = Ease.smooth(0.0F, 1.0F, y - low);
        return MathHelper.lerp(up, MathHelper.lerp(across, chance(left, low, seed), chance(left + 1, low, seed)),
                MathHelper.lerp(across, chance(left, low + 1, seed), chance(left + 1, low + 1, seed)));
    }

    private static float chance(int x, int y, int seed) {
        int mixed = x * 374_761_393 + y * 668_265_263 + seed * 1_274_126_177;
        mixed = (mixed ^ mixed >>> 13) * 1_274_126_177;
        return ((mixed ^ mixed >>> 16) & 0xFFFF) / 65535.0F;
    }

    private static void paintStars(BufferBuilder buffer, Random random) {
        Vector3f at = new Vector3f();
        for (int star = 0; star < STARS_IN_GROUP; star++) {
            direction(random, at);
            boolean isBig = random.nextInt(9) == 0;
            float size = isBig ? 0.34F + 0.16F * random.nextFloat() : 0.15F + 0.13F * random.nextFloat();
            int color = STARLIGHT[random.nextInt(STARLIGHT.length)];
            square(buffer, at, 0.0F, 0.0F, size, (isBig ? 255 : 120 + random.nextInt(120)) << 24 | color);
            if (isBig) {
                for (int side = -1; side <= 1; side += 2) {
                    square(buffer, at, side * size * 2.0F, 0.0F, size, 0x5A000000 | color);
                    square(buffer, at, 0.0F, side * size * 2.0F, size, 0x5A000000 | color);
                }
            }
        }
    }

    private static void square(BufferBuilder buffer, Vector3f at, float aside, float up, float half, int argb) {
        Vector3f right = new Vector3f(at).cross(1.0F, 0.0F, 0.0F).normalize();
        Vector3f above = new Vector3f(right).cross(at).normalize();
        for (int corner = 0; corner < 4; corner++) {
            float x = aside + (corner == 1 || corner == 2 ? half : -half);
            float y = up + (corner >= 2 ? half : -half);
            buffer.vertex(at.x * FAR + right.x * x + above.x * y, at.y * FAR + right.y * x + above.y * y, at.z * FAR + right.z * x + above.z * y)
                    .texture(0.5F, 0.5F).color(argb);
        }
    }

    private static void drawFalling(Matrix4f sky, float share, float brightness) {
        Vector3f aside = new Vector3f(FROM).cross(TOWARDS).normalize();
        float head = 0.55F * share;
        float alpha = brightness * Ease.smooth(0.0F, 0.15F, share) * Ease.smooth(1.0F, 0.6F, share);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        int pieces = 9;
        for (int piece = 0; piece < pieces; piece++) {
            float front = head - TAIL * piece / pieces;
            float back = head - TAIL * (piece + 1) / pieces;
            float half = 0.42F * (1.0F - piece / (float) pieces);
            int light = Math.round(255.0F * alpha * (1.0F - piece / (float) pieces));
            int color = light << 24 | (piece < 2 ? 0xFFFFFF : Ease.mix(0xCFE6FF, 0x7A8CFF, piece / (float) pieces));
            corner(buffer, sky, front, aside, half, color);
            corner(buffer, sky, front, aside, -half, color);
            corner(buffer, sky, back, aside, -half, color);
            corner(buffer, sky, back, aside, half, color);
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }

    private static void corner(BufferBuilder buffer, Matrix4f sky, float along, Vector3f aside, float half, int color) {
        Vector3f at = new Vector3f(FROM).add(new Vector3f(TOWARDS).mul(along)).normalize().mul(FAR).add(new Vector3f(aside).mul(half));
        buffer.vertex(sky, at.x, at.y, at.z).texture(0.5F, 0.5F).color(color);
    }

    /** Any direction, all equally likely. */
    private static void direction(Random random, Vector3f result) {
        do {
            result.set(random.nextFloat() * 2.0F - 1.0F, random.nextFloat() * 2.0F - 1.0F, random.nextFloat() * 2.0F - 1.0F);
        } while (result.lengthSquared() > 1.0F || result.lengthSquared() < 0.01F);
        result.normalize();
    }
}
