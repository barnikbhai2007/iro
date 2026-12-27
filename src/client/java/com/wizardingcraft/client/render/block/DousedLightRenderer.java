package com.wizardingcraft.client.render.block;

import com.wizardingcraft.block.entity.DousedLightBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;

/** Draws the lamp that was here, but with cold colours: its flame is painted on its texture. */
public final class DousedLightRenderer implements BlockEntityRenderer<DousedLightBlockEntity> {
    private final BlockRenderManager blocks;

    public DousedLightRenderer(BlockEntityRendererFactory.Context context) {
        blocks = context.getRenderManager();
    }

    @Override
    public void render(DousedLightBlockEntity dark, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        BlockState lamp = dark.lamp();
        blocks.getModelRenderer().render(matrices.peek(), new Cold(layers.getBuffer(RenderLayers.getEntityBlockLayer(lamp, false))), lamp,
                blocks.getModel(lamp), 1.0F, 1.0F, 1.0F, light, overlay);
    }

    /** Passes everything on, but takes most of the red and the yellow out. */
    private record Cold(VertexConsumer lamp) implements VertexConsumer {
        private static final float RED = 0.36F;
        private static final float GREEN = 0.4F;
        private static final float BLUE = 0.52F;

        @Override
        public VertexConsumer vertex(float x, float y, float z) {
            lamp.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            lamp.color(Math.round(red * RED), Math.round(green * GREEN), Math.round(blue * BLUE), alpha);
            return this;
        }

        @Override
        public VertexConsumer texture(float u, float v) {
            lamp.texture(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlay(int u, int v) {
            lamp.overlay(u, v);
            return this;
        }

        @Override
        public VertexConsumer light(int u, int v) {
            lamp.light(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            lamp.normal(x, y, z);
            return this;
        }
    }
}
