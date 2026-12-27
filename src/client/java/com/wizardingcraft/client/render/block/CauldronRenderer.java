package com.wizardingcraft.client.render.block;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.block.MagicalCauldronBlock;
import com.wizardingcraft.block.MagicalCauldronBlock.Contents;
import com.wizardingcraft.block.entity.MagicalCauldronBlockEntity;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Draws the liquid in a magical cauldron. It turns slowly, and fast after a stir, when its middle sinks. */
public final class CauldronRenderer implements BlockEntityRenderer<MagicalCauldronBlockEntity> {
    private static final Identifier LIQUID = WizardingCraft.id("block/brew_surface");
    private static final int CORNERS = 8;
    private static final float RADIUS = 5.75F / 16.0F;
    private static final float DEPTH = 0.13F;
    private static final float DRIFT = 0.012F;

    public CauldronRenderer(BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(MagicalCauldronBlockEntity cauldron, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        Contents contents = cauldron.getCachedState().get(MagicalCauldronBlock.CONTENTS);
        if (contents == Contents.NOTHING || cauldron.getWorld() == null) {
            return;
        }
        float swirl = cauldron.swirl(tickDelta);
        float time = cauldron.getWorld().getTime() % 24_000L + tickDelta;
        // A stir adds exactly one turn, so that nothing jumps when it is over.
        float turn = time * DRIFT + MathHelper.TAU * (1.0F - swirl * swirl);
        int rgb = cauldron.shownColor(tickDelta);
        boolean bright = contents == Contents.BREW;
        int shine = bright ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light;
        float simmer = cauldron.isBoiling() ? 0.012F * MathHelper.sin(time * 0.35F) : 0.0F;

        Sprite sprite = MinecraftClient.getInstance().getSpriteAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE).apply(LIQUID);
        VertexConsumer consumer = layers.getBuffer(TexturedRenderLayers.getEntityTranslucentCull());
        matrices.push();
        matrices.translate(0.5, MagicalCauldronBlockEntity.SURFACE + simmer, 0.5);
        MatrixStack.Entry entry = matrices.peek();
        for (int corner = 0; corner < CORNERS; corner += 2) {
            vertex(consumer, entry, sprite, 0.0F, 0.0F, -DEPTH * swirl, turn, rgb, shine);
            for (int next = 2; next >= 0; next--) {
                float angle = MathHelper.TAU * (corner + next + 0.5F) / CORNERS;
                vertex(consumer, entry, sprite, MathHelper.cos(angle), MathHelper.sin(angle), 0.02F * swirl, turn, rgb, shine);
            }
        }
        matrices.pop();
        if (bright || swirl > 0.0F) {
            float glow = (bright ? 0.42F + 0.1F * MathHelper.sin(time * 0.09F) : 0.0F) + 0.5F * swirl;
            Vec3d surface = cauldron.surface();
            FxStage.sketch(cauldron, canvas -> {
                canvas.disc(FxTexture.GLOW, Blend.GLOW, surface.add(0.0, 0.03, 0.0), new Vec3d(0.0, 1.0, 0.0), 0.62, 0.0, Ease.deep(rgb), glow);
                canvas.sprite(FxTexture.GLOW, Blend.GLOW, surface.add(0.0, 0.15, 0.0), 0.75, 0.0, Ease.deep(rgb), glow * 0.45F);
            });
        }
    }

    private static void vertex(VertexConsumer consumer, MatrixStack.Entry entry, Sprite sprite, float x, float z, float y, float turn, int rgb, int light) {
        float u = 0.5F + 0.47F * (x * MathHelper.cos(turn) - z * MathHelper.sin(turn));
        float v = 0.5F + 0.47F * (x * MathHelper.sin(turn) + z * MathHelper.cos(turn));
        consumer.vertex(entry, x * RADIUS, y, z * RADIUS).color(0xFF000000 | rgb).texture(sprite.getFrameU(u), sprite.getFrameV(v))
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0.0F, 1.0F, 0.0F);
    }
}
