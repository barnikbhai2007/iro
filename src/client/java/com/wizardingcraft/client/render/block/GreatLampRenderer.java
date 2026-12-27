package com.wizardingcraft.client.render.block;

import com.wizardingcraft.block.entity.GreatLampBlockEntity;
import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** The star in the lighthouse, and the two beams that its turning cage sends out over the sea. */
public final class GreatLampRenderer implements BlockEntityRenderer<GreatLampBlockEntity> {
    private static final float DEGREES_PER_TICK = 1.1F;
    private static final double HEART = 2.31;
    private static final double REACH = 110.0;
    private static final int WARM = 0xFFDF8A;
    private static final int FAR = 0xFFC45A;

    public GreatLampRenderer(BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(GreatLampBlockEntity lamp, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        if (!(lamp.getWorld() instanceof ClientWorld world)) {
            return;
        }
        float turn = (world.getTime() % 3600L + tickDelta) * DEGREES_PER_TICK % 360.0F;
        Mesh mesh = Meshes.get("great_lamp").rest();
        float spin = turn * MathHelper.RADIANS_PER_DEGREE;
        mesh.part("star").turn(0.6F, -spin * 2.0F, 0.6F);
        mesh.part("spark").turn(-0.6F, spin * 2.0F, 0.3F);
        matrices.push();
        matrices.translate(0.5, 0.0, 0.5);
        matrices.push();
        matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(turn));
        mesh.draw(matrices, layers, LightmapTextureManager.pack(12, LightmapTextureManager.getSkyLightCoordinates(light)));
        matrices.pop();
        matrices.pop();
        // In daylight one sees the star, but hardly its beams.
        float dark = MathHelper.clamp(1.35F - world.getStarBrightness(tickDelta) < 0.0F ? 1.0F : 0.22F + 1.5F * world.getStarBrightness(tickDelta), 0.0F, 1.0F);
        float gloom = Math.max(dark, 0.7F * world.getRainGradient(tickDelta));
        FxStage.sketch(lamp, canvas -> shine(canvas, Vec3d.ofBottomCenter(lamp.getPos()).add(0.0, HEART, 0.0), turn, gloom));
    }

    private static void shine(FxCanvas canvas, Vec3d heart, float turn, float gloom) {
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, heart, 7.0, 0.0, FAR, 0.35F + 0.3F * gloom);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, heart, 5.0, canvas.time() * 0.01, WARM, 0.4F + 0.3F * gloom);
        for (int side = 0; side < 2; side++) {
            double angle = Math.toRadians(turn + side * 180.0);
            Vec3d out = new Vec3d(Math.sin(angle), -0.035, -Math.cos(angle));
            Vec3d[] ray = new Vec3d[9];
            for (int i = 0; i < ray.length; i++) {
                ray[i] = heart.add(out.multiply(1.5 + REACH * i / (ray.length - 1)));
            }
            canvas.ribbon(FxTexture.BEAM, Blend.GLOW, ray, 4.6F, Taper.TAIL, WARM, FAR, 0.4F * gloom, 0.0F, 40.0F);
            canvas.ribbon(FxTexture.BEAM, Blend.GLOW, ray, 1.6F, Taper.TAIL, 0xFFF6D8, WARM, 0.45F * gloom, 0.0F, 40.0F);
        }
    }

    @Override
    public boolean rendersOutsideBoundingBox(GreatLampBlockEntity lamp) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 256;
    }
}
