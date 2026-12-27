package com.wizardingcraft.client.render.block;

import com.wizardingcraft.block.GateBlock;
import com.wizardingcraft.block.entity.GateBlockEntity;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.vfx.LastLightSky;
import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.galeball.GateKind;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** Draws the eight-sided ring of a goal gate, up to six blocks wide. */
public final class GateRenderer implements BlockEntityRenderer<GateBlockEntity> {
    private static final int EMBER = 0xFF8A1E;
    private static final int GOLD = 0xFFD24A;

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
        if (LastLightSky.share() > 0.0F) {
            FxStage.sketch(gate, canvas -> glow(canvas, gate, block.kind(), state.get(GateBlock.AXIS)));
        }
    }

    /** In the Last Light, when every goal counts double, the gates are what one sees best. */
    private static void glow(FxCanvas canvas, GateBlockEntity gate, GateKind kind, Direction.Axis axis) {
        Vec3d middle = Vec3d.ofBottomCenter(gate.getPos()).add(0.0, kind.centerHeight(), 0.0);
        Basis plane = Basis.facing(Vec3d.of(Direction.from(axis, Direction.AxisDirection.POSITIVE).getVector()));
        float strength = LastLightSky.share() * (0.75F + 0.25F * MathHelper.sin(canvas.time() * 0.16F + kind.ordinal() * 1.4F));
        canvas.hoop(Blend.GLOW, middle, plane, kind.radius() * 1.24, 0.34, EMBER, strength);
        canvas.hoop(Blend.GLOW, middle, plane, kind.radius() * 1.05, 0.1, GOLD, strength);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, middle, kind.radius() * 2.3, 0.0, EMBER, strength * 0.28F);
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
