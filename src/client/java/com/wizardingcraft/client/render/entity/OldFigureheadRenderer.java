package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.entity.OldFigureheadEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** Draws the Old Figurehead, which sways when it is hit. Its lantern has the colour of the last spell that found it. */
public final class OldFigureheadRenderer extends EntityRenderer<OldFigureheadEntity> {
    private static final String SHAPE = "old_figurehead";
    private static final float SHADOW = 0.42F;
    /** The lantern hangs from its hands, so it swings a little further than the wood it hangs on. */
    private static final float SWING = 1.35F;
    private static final int UNLIT = 0x3A3630;

    public OldFigureheadRenderer(EntityRendererFactory.Context context) {
        super(context);
        shadowRadius = SHADOW;
    }

    @Override
    public void render(OldFigureheadEntity figure, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        float facing = figure.getYaw(tickDelta);
        float leanX = figure.swayX(tickDelta);
        float leanZ = figure.swayZ(tickDelta);
        float time = figure.age + tickDelta;
        float brightness = switch (figure.mode()) {
            case STILL -> 0.35F;
            case ANSWERS -> 0.85F + 0.06F * (float) Math.sin(time * 0.11F);
            // It is itching to fight.
            case DUELS -> 0.86F + 0.14F * (float) Math.sin(time * 0.35F);
        };
        int glow = figure.lanternColor();

        Mesh mesh = Meshes.get(SHAPE).rest();
        // From the directions of the world to those of the figure.
        double turn = Math.toRadians(180.0F - facing);
        float side = (float) (leanX * Math.cos(turn) - leanZ * Math.sin(turn));
        float back = (float) (leanX * Math.sin(turn) + leanZ * Math.cos(turn));
        mesh.part("figure").turn(back, 0.0F, -side);
        float draught = 0.035F * (float) Math.sin(time * 0.07F);
        mesh.part("lantern").turn(-back * SWING + draught, 0.0F, side * SWING);
        mesh.part("lamp").tint = 0xFF000000 | Ease.mix(UNLIT, Ease.mix(glow, 0xFFFFFF, 0.35F), brightness);

        matrices.push();
        float scale = figure.getScale();
        matrices.scale(scale, scale, scale);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - facing));
        mesh.draw(matrices, layers, light);
        matrices.pop();

        double height = figure.spellSource(tickDelta).y - figure.getLerpedPos(tickDelta).y;
        Vec3d lantern = figure.spellSource(tickDelta).add(leanX * height, 0.0, leanZ * height);
        FxStage.sketch(figure, canvas -> {
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, lantern, 0.62 * scale, 0.0, glow, 0.75F * brightness, 0.25);
            canvas.sprite(FxTexture.FLARE, Blend.GLOW, lantern, 0.3 * scale, time * 0.01, glow, 0.7F * brightness, 0.25);
        });
        super.render(figure, yaw, tickDelta, matrices, layers, light);
    }

    @Override
    public Identifier getTexture(OldFigureheadEntity figure) {
        return Meshes.get(SHAPE).texture();
    }
}
