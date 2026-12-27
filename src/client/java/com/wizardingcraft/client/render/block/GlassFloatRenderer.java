package com.wizardingcraft.client.render.block;

import com.wizardingcraft.block.entity.GlassFloatBlockEntity;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** Draws a glass float drifting slowly in the air, with a soft halo of lamplight. */
public final class GlassFloatRenderer implements BlockEntityRenderer<GlassFloatBlockEntity> {
    private static final int LAMPLIGHT = 0xFFB347;
    private static final double HALO = 1.15;

    private final BlockRenderManager blocks;
    private final Random random = Random.create();

    public GlassFloatRenderer(BlockEntityRendererFactory.Context context) {
        this.blocks = context.getRenderManager();
    }

    @Override
    public void render(GlassFloatBlockEntity glassFloat, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        World world = glassFloat.getWorld();
        if (world == null) {
            return;
        }
        BlockPos pos = glassFloat.getPos();
        double time = world.getTime() + tickDelta;
        double phase = glassFloat.phase();
        double x = Math.sin(time * 0.017 + phase) * 0.035;
        double y = Math.sin(time * 0.043 + phase) * 0.09 + Math.sin(time * 0.019 + phase * 3.0) * 0.05;
        double z = Math.cos(time * 0.023 + phase * 2.0) * 0.035;
        double turn = phase * 40.0 + Math.sin(time * 0.011 + phase) * 24.0;

        matrices.push();
        matrices.translate(0.5 + x, y, 0.5 + z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) turn));
        matrices.translate(-0.5, 0.0, -0.5);
        blocks.getModelRenderer().render(world, blocks.getModel(glassFloat.getCachedState()), glassFloat.getCachedState(), pos, matrices,
                layers.getBuffer(TexturedRenderLayers.getEntityTranslucentCull()), false, random, 0L, OverlayTexture.DEFAULT_UV);
        matrices.pop();

        Vec3d middle = Vec3d.of(pos).add(0.5 + x, 0.5 + y, 0.5 + z);
        float flicker = (float) (0.30 + 0.04 * Math.sin(time * 0.31 + phase * 5.0) + 0.03 * Math.sin(time * 0.73 + phase));
        FxStage.sketch(glassFloat, canvas -> canvas.sprite(FxTexture.GLOW, Blend.GLOW, middle, HALO, 0.0, LAMPLIGHT, flicker, 0.6));
    }

    @Override
    public int getRenderDistance() {
        return 96;
    }
}
