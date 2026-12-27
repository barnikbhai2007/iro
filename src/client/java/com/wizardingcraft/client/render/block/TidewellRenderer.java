package com.wizardingcraft.client.render.block;

import com.wizardingcraft.block.TidewellBlock;
import com.wizardingcraft.block.entity.TidewellBlockEntity;
import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Moonlight that stands over a lit well: a pale shaft, two rings that rise in it, and sparks. */
public final class TidewellRenderer implements BlockEntityRenderer<TidewellBlockEntity> {
    private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
    private static final int MOON = 0xCFE2FF;
    private static final int DEEP = 0x5B7BE8;
    private static final double HEIGHT = 2.6;
    private static final int SPARKS = 9;

    public TidewellRenderer(BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(TidewellBlockEntity well, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        if (well.getCachedState().get(TidewellBlock.LIT)) {
            Vec3d pool = Vec3d.ofBottomCenter(well.getPos()).add(0.0, 0.5, 0.0);
            FxStage.sketch(well, canvas -> shine(canvas, pool));
        }
    }

    private static void shine(FxCanvas canvas, Vec3d pool) {
        float t = canvas.time();
        // Whoever stands in it should still see where they are going.
        double beside = canvas.eye().subtract(pool).horizontalLength();
        float outside = (float) MathHelper.clamp((beside - 0.5) / 1.2, 0.12, 1.0);
        float breath = 0.85F + 0.15F * MathHelper.sin(t * 0.08F);
        canvas.disc(FxTexture.GLOW, Blend.GLOW, pool.add(0.0, 0.03, 0.0), UP, 0.8, 0.0, DEEP, 0.8F * breath);
        canvas.disc(FxTexture.CIRCLE_TIDE, Blend.GLOW, pool.add(0.0, 0.05, 0.0), UP, 0.36, t * 0.02, MOON, 0.8F);
        Vec3d[] shaft = {pool.add(0.0, HEIGHT, 0.0), pool};
        canvas.ribbon(FxTexture.SHAFT, Blend.GLOW, shaft, 0.42, Taper.NONE, DEEP, MOON, 0.5F * breath * outside, 0.0, HEIGHT);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, pool.add(0.0, 0.35, 0.0), 1.1, 0.0, DEEP, 0.45F * outside);
        for (int ring = 0; ring < 2; ring++) {
            float climbed = (t * 0.012F + ring * 0.5F) % 1.0F;
            float shown = MathHelper.sin(climbed * MathHelper.PI) * outside;
            canvas.hoop(Blend.GLOW, pool.add(0.0, climbed * HEIGHT * 0.8, 0.0), Basis.facing(UP), 0.38 + 0.1 * climbed, 0.08, MOON, shown * 0.7F);
        }
        for (int spark = 0; spark < SPARKS; spark++) {
            float climbed = (t * 0.016F * (0.8F + 0.05F * spark) + spark * 0.37F) % 1.0F;
            double angle = spark * 2.4 + t * 0.03;
            double out = 0.1 + 0.27 * ((spark * 0.618) % 1.0);
            Vec3d at = pool.add(Math.cos(angle) * out, climbed * HEIGHT * 0.9, Math.sin(angle) * out);
            canvas.sprite(FxTexture.SHAPES, Blend.GLOW, Shape.SPARKLE.ordinal(), at, 0.09 * (1.0 - 0.5 * climbed), 0.0, MOON, MathHelper.sin(climbed * MathHelper.PI) * (0.3F + 0.7F * outside));
        }
    }

    @Override
    public boolean rendersOutsideBoundingBox(TidewellBlockEntity well) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 96;
    }
}
