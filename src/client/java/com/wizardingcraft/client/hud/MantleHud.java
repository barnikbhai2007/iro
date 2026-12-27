package com.wizardingcraft.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.item.artifact.FogweaveMantleItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Silver fog around the edge of the view tells whoever wears the mantle that nobody sees them. */
public final class MantleHud {
    private static final Identifier FOG = WizardingCraft.id("textures/fx/vignette.png");
    private static final float STEP = 0.07F;

    private static float shown;
    private static float before;

    private MantleHud() {
    }

    public static void tick(MinecraftClient client) {
        before = shown;
        boolean hidden = client.player != null && FogweaveMantleItem.hides(client.player) && client.options.getPerspective().isFirstPerson();
        shown = MathHelper.clamp(shown + (hidden ? STEP : -STEP), 0.0F, 1.0F);
    }

    public static void reset() {
        shown = 0.0F;
        before = 0.0F;
    }

    public static void render(DrawContext context, RenderTickCounter counter) {
        float share = MathHelper.lerp(counter.getTickDelta(false), before, shown);
        if (share <= 0.0F) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        float time = client.player == null ? 0.0F : client.player.age + counter.getTickDelta(false);
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        RenderSystem.enableBlend();
        context.setShaderColor(0.86F, 0.93F, 1.0F, share * (0.5F + 0.07F * MathHelper.sin(time * 0.07F)));
        context.drawTexture(FOG, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }
}
