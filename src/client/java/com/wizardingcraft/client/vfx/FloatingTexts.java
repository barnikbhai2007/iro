package com.wizardingcraft.client.vfx;

import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.network.payload.FloatingTextPayload;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.OrderedText;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Numbers and names that pop up in the world, rise a little and fade. Drawn after all effects, so that they stay
 * readable. New ones push older ones at the same spot up.
 */
public final class FloatingTexts {
    private static final int MOST = 64;
    private static final float POP_TICKS = 5.0F;
    private static final float FADE_TICKS = 9.0F;
    private static final double RISE = 0.45;
    /** Blocks for each pixel of a letter at size 1. */
    private static final float PIXEL = 0.25F / 8.0F;
    private static final int LINE_HEIGHT = 10;
    private static final float CAPTION_SIZE = 0.55F;
    /** Whoever says more than this, in pixels, needs a second line. */
    private static final int WIDEST = 120;
    /** So many blocks nearer to the eye than they are, so that a wall or a body right behind the words does not cut them off. */
    private static final double FORWARD = 1.4;
    private static final double NEAREST = 0.6;
    /** Popups closer to each other than this, in blocks, share a column. */
    private static final double SAME_SPOT = 1.2;
    private static final float PUSH_SPEED = 0.45F;
    /** From this far away on they keep their size on the screen, up to a point. */
    private static final double READING_DISTANCE = 5.5;
    private static final float MOST_STRETCH = 5.0F;
    private static final int INK = 0x120D1C;
    /** The game takes a colour that is all but see-through for one without any alpha, and draws it solid. */
    private static final int LEAST_ALPHA = 10;

    private static final class Popup {
        private final FloatingTextPayload content;
        private final List<OrderedText> lines;
        private int age;
        /** How far newer ones have pushed it up, in blocks for somebody who stands close. */
        private float pushed;
        private float previouslyPushed;
        private float push;

        private Popup(FloatingTextPayload content) {
            this.content = content;
            lines = MinecraftClient.getInstance().textRenderer.wrapLines(content.text(), WIDEST);
        }

        private float height() {
            return PIXEL * content.size() * LINE_HEIGHT * (lines.size() + (content.caption().getString().isEmpty() ? 0.0F : CAPTION_SIZE));
        }
    }

    private static final List<Popup> SHOWN = new ArrayList<>();

    private FloatingTexts() {
    }

    public static void show(FloatingTextPayload text) {
        if (SHOWN.size() >= MOST) {
            SHOWN.removeFirst();
        }
        Popup newest = new Popup(text);
        for (Popup older : SHOWN) {
            if (older.content.pos().squaredDistanceTo(text.pos()) < SAME_SPOT * SAME_SPOT) {
                older.push += newest.height();
            }
        }
        SHOWN.add(newest);
    }

    public static void tick() {
        SHOWN.removeIf(popup -> ++popup.age >= popup.content.durationTicks());
        for (Popup popup : SHOWN) {
            popup.previouslyPushed = popup.pushed;
            popup.pushed += (popup.push - popup.pushed) * PUSH_SPEED;
        }
    }

    public static void reset() {
        SHOWN.clear();
    }

    public static void render(WorldRenderContext context) {
        if (SHOWN.isEmpty()) {
            return;
        }
        VertexConsumerProvider.Immediate layers = MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();
        float tickDelta = context.tickCounter().getTickDelta(false);
        for (Popup popup : SHOWN) {
            draw(popup, context, tickDelta, layers);
        }
        layers.draw();
    }

    private static void draw(Popup popup, WorldRenderContext context, float tickDelta, VertexConsumerProvider layers) {
        FloatingTextPayload content = popup.content;
        float age = popup.age + tickDelta;
        int alpha = Math.round(255.0F * Ease.clamp((content.durationTicks() - age) / FADE_TICKS));
        if (alpha < LEAST_ALPHA) {
            return;
        }
        Vec3d at = content.pos().subtract(context.camera().getPos());
        double distance = at.length();
        float stretch = MathHelper.clamp((float) (distance / READING_DISTANCE), 1.0F, MOST_STRETCH);
        double lift = RISE * Ease.out(age / content.durationTicks()) + stretch * MathHelper.lerp(tickDelta, popup.previouslyPushed, popup.pushed);
        double near = distance > NEAREST ? Math.max(distance - FORWARD, NEAREST) / distance : 1.0;
        float scale = (float) near * PIXEL * content.size() * stretch * Ease.outBack(age / POP_TICKS);

        MatrixStack matrices = new MatrixStack();
        matrices.translate(at.x * near, (at.y + lift) * near, at.z * near);
        matrices.multiply(context.camera().getRotation());
        matrices.scale(scale, -scale, scale);
        // It flashes white as it pops up.
        int color = Ease.mix(0xFFFFFF, content.color(), Ease.clamp(age / POP_TICKS));
        for (OrderedText line : popup.lines.reversed()) {
            drawLine(line, color, alpha, matrices, layers);
            matrices.translate(0.0F, -LINE_HEIGHT, 0.0F);
        }
        matrices.translate(0.0F, LINE_HEIGHT * (0.5F - 0.5F * CAPTION_SIZE), 0.0F);
        matrices.scale(CAPTION_SIZE, CAPTION_SIZE, CAPTION_SIZE);
        drawLine(content.caption().asOrderedText(), color, alpha, matrices, layers);
    }

    /** One line around the middle of the matrices. */
    private static void drawLine(OrderedText line, int color, int alpha, MatrixStack matrices, VertexConsumerProvider layers) {
        TextRenderer text = MinecraftClient.getInstance().textRenderer;
        text.drawWithOutline(line, -text.getWidth(line) / 2.0F, -text.fontHeight / 2.0F,
                alpha << 24 | color, alpha << 24 | INK, matrices.peek().getPositionMatrix(), layers, LightmapTextureManager.MAX_LIGHT_COORDINATE);
    }
}
