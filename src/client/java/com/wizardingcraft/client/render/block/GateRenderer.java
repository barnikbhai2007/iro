package com.wizardingcraft.client.render.block;

import com.wizardingcraft.block.GateBlock;
import com.wizardingcraft.block.entity.GateBlockEntity;
import com.wizardingcraft.client.render.mesh.Meshes;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;

/** Draws the eight-sided ring of a goal gate, up to six blocks wide. */
public final class GateRenderer implements BlockEntityRenderer<GateBlockEntity> {
    public GateRenderer(BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(GateBlockEntity gate, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        BlockState state = gate.getCachedState();
        if (!(state.getBlock() instanceof GateBlock block)) {
            return;
        }
        matrices.push();
        matrices.translate(0.5, 0.0, 0.5);
        if (state.get(GateBlock.AXIS) == Direction.Axis.X) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0F));
        }
        Meshes.get(block.kind().asString()).rest().draw(matrices, layers, light);
        matrices.pop();
    }

    @Override
    public boolean rendersOutsideBoundingBox(GateBlockEntity gate) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 192;
    }
}
