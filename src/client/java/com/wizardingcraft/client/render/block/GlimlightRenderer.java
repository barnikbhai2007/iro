package com.wizardingcraft.client.render.block;

import com.wizardingcraft.block.entity.GlimlightBlockEntity;
import com.wizardingcraft.client.vfx.effect.GoldenOrb;
import com.wizardingcraft.client.vfx.engine.FxStage;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;

/** Draws the orb that a Glimlight is. */
public final class GlimlightRenderer implements BlockEntityRenderer<GlimlightBlockEntity> {
    private static final double SIZE = 0.15;

    public GlimlightRenderer(BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(GlimlightBlockEntity glimlight, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        BlockPos pos = glimlight.getPos();
        double seed = (pos.getX() * 1.7 + pos.getY() * 0.9 + pos.getZ() * 2.3) % 6.28;
        FxStage.sketch(glimlight, canvas -> GoldenOrb.draw(canvas, pos.toCenterPos().add(0.0, 0.12 * Math.sin(canvas.time() * 0.05 + seed), 0.0), SIZE, seed));
    }

    @Override
    public boolean rendersOutsideBoundingBox(GlimlightBlockEntity glimlight) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 96;
    }
}
