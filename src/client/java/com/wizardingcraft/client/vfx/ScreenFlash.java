package com.wizardingcraft.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;

/**
 * A coloured glow around the edge of the screen that fades out.
 *
 * <p>Softened for players who turned on "Hide Lightning Flashes".
 */
public final class ScreenFlash {
    private static final Identifier VIGNETTE = Identifier.ofVanilla("textures/misc/vignette.png");
    private static final float REDUCED_STRENGTH = 0.25F;

    private static int color;
    private static float strength;
    private static int age;
    private static int duration;

    private ScreenFlash() {
    }

    static void start(int rgb, float amount, int durationTicks) {
        color = rgb;
        strength = MathHelper.clamp(amount, 0.0F, 1.0F);
        age = 0;
        duration = durationTicks;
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

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (age >= duration) {
            return;
        }
        float fade = 1.0F - MathHelper.clamp((age + tickCounter.getTickDelta(false)) / duration, 0.0F, 1.0F);
        float glow = strength * fade * fade;
        if (MinecraftClient.getInstance().options.getHideLightningFlashes().getValue()) {
            glow *= REDUCED_STRENGTH;
        }

        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        // The vignette texture is white at the edges and black in the middle. Screen blending lets
        // the white part add light and leaves the black part of the picture untouched.
        RenderSystem.blendFunc(GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ONE_MINUS_SRC_COLOR);
        context.setShaderColor(
                glow * ColorHelper.Argb.getRed(color) / 255.0F,
                glow * ColorHelper.Argb.getGreen(color) / 255.0F,
                glow * ColorHelper.Argb.getBlue(color) / 255.0F,
                1.0F);
        context.drawTexture(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
