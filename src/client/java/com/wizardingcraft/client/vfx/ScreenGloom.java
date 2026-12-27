package com.wizardingcraft.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.wizardingcraft.client.vfx.engine.Ease;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Darkness that closes in from the edge of the screen and lifts again. */
public final class ScreenGloom {
    private static final Identifier VIGNETTE = Identifier.ofVanilla("textures/misc/vignette.png");
    private static final float CLOSING_TICKS = 6.0F;
    /** Whoever is this far away sees half as much of it, and at the end of its range there is none. */
    private static final double NEAR = 10.0;
    private static final double FAR = 64.0;
    /** How dark the very middle gets. */
    private static final float ALL_OVER = 0.42F;

    private static float strength;
    private static int age;
    private static int duration;

    private ScreenGloom() {
    }

    static void start(Vec3d source, float amount, int durationTicks) {
        double distance = MinecraftClient.getInstance().gameRenderer.getCamera().getPos().distanceTo(source);
        float reached = MathHelper.clamp(amount, 0.0F, 1.0F) * (float) MathHelper.clampedMap(distance, NEAR, FAR, 1.0, 0.0);
        if (reached > strengthAt(0.0F)) {
            strength = reached;
            age = 0;
            duration = durationTicks;
        }
    }

    private static float strengthAt(float tickDelta) {
        float t = age + tickDelta;
        return t >= duration ? 0.0F : strength * Ease.smooth(0.0F, CLOSING_TICKS, t) * (1.0F - Ease.smooth(duration * 0.4F, duration, t));
    }

    public static void tick() {
        if (age < duration) {
            age++;
        }
    }

    public static void reset() {
        age = 0;
        duration = 0;
    }

    public static void render(DrawContext context, RenderTickCounter counter) {
        float dark = strengthAt(counter.getTickDelta(false));
        if (dark <= 0.0F) {
            return;
        }
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        context.fill(0, 0, width, height, -90, Math.round(dark * ALL_OVER * 255.0F) << 24 | 0x05030A);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        // As the game draws its own: the white edge of the picture takes light away, the black middle leaves it.
        RenderSystem.blendFunc(GlStateManager.SrcFactor.ZERO, GlStateManager.DstFactor.ONE_MINUS_SRC_COLOR);
        context.setShaderColor(dark, dark, dark * 0.96F, 1.0F);
        for (int layer = 0; layer < 2; layer++) {
            context.drawTexture(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);
        }
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
