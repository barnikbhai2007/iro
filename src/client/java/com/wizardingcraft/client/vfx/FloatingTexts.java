package com.wizardingcraft.client.vfx;

import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.network.payload.FloatingTextPayload;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Numbers and names that pop up in the world, rise a little and fade. Drawn after all effects, so that they stay readable. */
public final class FloatingTexts {
    private static final int MOST = 64;
    private static final float POP_TICKS = 5.0F;
    private static final float FADE_TICKS = 9.0F;
    private static final double RISE = 0.85;
    private static final double DRIFT = 0.3;
    /** Blocks for each pixel of a letter at size 1. */
    private static final float PIXEL = 0.25F / 8.0F;
    /** From this far away on they keep their size on the screen, up to a point. */
    private static final double READING_DISTANCE = 9.0;
    private static final float MOST_STRETCH = 3.0F;
    private static final int INK = 0x120D1C;
    /** The game takes a colour that is all but see-through for one without any alpha, and draws it solid. */
    private static final int LEAST_ALPHA = 10;

    private static final class Popup {
        private final FloatingTextPayload content;
        private final double drift = (FxStage.random().nextDouble() * 2.0 - 1.0) * DRIFT;
        private int age;

        private Popup(FloatingTextPayload content) {
            this.content = content;
        }
    }

    private static final List<Popup> SHOWN = new ArrayList<>();

    private FloatingTexts() {
    }

    public static void show(FloatingTextPayload text) {
        if (SHOWN.size() >= MOST) {
            SHOWN.removeFirst();
        }
        SHOWN.add(new Popup(text));
    }

    public static void tick() {
        SHOWN.removeIf(popup -> ++popup.age >= popup.content.durationTicks());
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
        float gone = age / content.durationTicks();
        int alpha = Math.round(255.0F * Ease.clamp((content.durationTicks() - age) / FADE_TICKS));
        if (alpha < LEAST_ALPHA) {
            return;
        }
        Vec3d right = new Vec3d(context.camera().getDiagonalPlane()).negate();
        Vec3d at = content.pos().add(0.0, RISE * Ease.out(gone), 0.0).add(right.multiply(popup.drift * Ease.out(gone))).subtract(context.camera().getPos());
        float stretch = MathHelper.clamp((float) (at.length() / READING_DISTANCE), 1.0F, MOST_STRETCH);
        float scale = PIXEL * content.size() * stretch * Ease.outBack(age / POP_TICKS);

        MatrixStack matrices = new MatrixStack();
        matrices.translate(at.x, at.y, at.z);
        matrices.multiply(context.camera().getRotation());
        matrices.scale(scale, -scale, scale);
        TextRenderer text = MinecraftClient.getInstance().textRenderer;
        // It flashes white as it pops up.
        int color = Ease.mix(0xFFFFFF, content.color(), Ease.clamp(age / POP_TICKS));
        text.drawWithOutline(content.text().asOrderedText(), -text.getWidth(content.text()) / 2.0F, -text.fontHeight / 2.0F,
                alpha << 24 | color, alpha << 24 | Ease.mix(content.color(), INK, 0.85F), matrices.peek().getPositionMatrix(), layers, LightmapTextureManager.MAX_LIGHT_COORDINATE);
    }
}
