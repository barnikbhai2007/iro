package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.entity.spell.LanternWhaleEntity;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.RotationAxis;

/** Draws the Lantern Whale as a see-through shape of light. Its wake and its splashes are drawn by WhaleFx. */
public final class LanternWhaleRenderer extends EntityRenderer<LanternWhaleEntity> {
    private static final String SHAPE = "lantern_whale";
    private static final float FADE_IN_TICKS = 4.0F;
    private static final float FADE_OUT_TICKS = 5.0F;
    private static final float BODY_ALPHA = 0.92F;
    /** How much light it adds on top of what lies behind it. */
    private static final float SHINE = 0.42F;

    /** Every joint of the tail beats a little later than the one before it. */
    private static final float BEAT_SPEED = 0.34F;
    private static final float LAG = 0.75F;

    public LanternWhaleRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public void render(LanternWhaleEntity whale, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        // Its place on screen is between where it was in the last tick and where it is now.
        float swum = whale.age - 1.0F + tickDelta;
        float shown = Ease.smooth(0.0F, FADE_IN_TICKS, swum) * Ease.smooth(0.0F, FADE_OUT_TICKS, LanternWhaleEntity.SWIM_TICKS - swum);
        if (shown <= 0.0F) {
            return;
        }
        Mesh mesh = pose(swum);
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-whale.getPitch(tickDelta)));
        matrices.scale(whale.size(), whale.size(), whale.size());
        mesh.draw(matrices, layers.getBuffer(RenderLayer.getEntityTranslucentEmissive(mesh.texture())),
                LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, ColorHelper.Argb.fromFloats(BODY_ALPHA * shown, 1.0F, 1.0F, 1.0F));
        // This layer only adds, and takes no notice of how see-through a colour is.
        float shine = SHINE * shown;
        mesh.draw(matrices, layers.getBuffer(RenderLayer.getEyes(mesh.texture())),
                LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, ColorHelper.Argb.fromFloats(1.0F, shine, shine, shine));
        matrices.pop();
        super.render(whale, yaw, tickDelta, matrices, layers, light);
    }

    private static Mesh pose(float swum) {
        Mesh mesh = Meshes.get(SHAPE).rest();
        float beat = swum * BEAT_SPEED;
        mesh.part("loin").turn(0.14F * (float) Math.sin(beat), 0.0F, 0.0F);
        mesh.part("tail").turn(0.24F * (float) Math.sin(beat - LAG), 0.0F, 0.0F);
        mesh.part("fluke").turn(0.42F * (float) Math.sin(beat - 2.0F * LAG), 0.0F, 0.0F);
        float flap = 0.32F * (float) Math.sin(beat * 0.8F + 0.6F);
        float row = 0.16F * (float) Math.cos(beat * 0.8F + 0.6F);
        mesh.part("left_fin").turn(row, 0.0F, -flap);
        mesh.part("right_fin").turn(row, 0.0F, flap);
        return mesh;
    }

    /** Its box is far smaller than the whale, so the box cannot tell whether any of it is on screen. */
    @Override
    public boolean shouldRender(LanternWhaleEntity whale, Frustum frustum, double x, double y, double z) {
        return whale.shouldRender(x, y, z);
    }

    @Override
    public Identifier getTexture(LanternWhaleEntity whale) {
        return Meshes.get(SHAPE).texture();
    }
}
