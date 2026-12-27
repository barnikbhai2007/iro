package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.entity.keeper.KeeperEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Draws the keepers. Each is busy with a trade until somebody comes in. */
public final class KeeperRenderer extends EntityRenderer<KeeperEntity> {
    private static final float SHADOW = 0.45F;
    /** As tall as players, who are drawn a little smaller than their models. */
    private static final float SIZE = 0.9375F;
    private static final float DEGREE = MathHelper.PI / 180.0F;

    private final String shape;

    public KeeperRenderer(EntityRendererFactory.Context context, String shape) {
        super(context);
        this.shape = shape;
        shadowRadius = SHADOW;
    }

    @Override
    public void render(KeeperEntity keeper, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        float time = keeper.age + tickDelta;
        float body = MathHelper.lerpAngleDegrees(tickDelta, keeper.prevBodyYaw, keeper.bodyYaw);
        float head = MathHelper.wrapDegrees(MathHelper.lerpAngleDegrees(tickDelta, keeper.prevHeadYaw, keeper.headYaw) - body);

        Mesh mesh = Meshes.get(shape).rest();
        float breath = MathHelper.sin(time * 0.075F);
        mesh.part("body").move(0.0F, 0.1F * breath, 0.0F);
        mesh.part("head").turn(-keeper.getPitch(tickDelta) * DEGREE + 0.015F * breath, -head * DEGREE, 0.02F * MathHelper.sin(time * 0.031F));
        float greeting = keeper.greeting(tickDelta);
        switch (keeper.role()) {
            case WANDWRIGHT -> polish(mesh, time, greeting);
            case BROOMWRIGHT -> salute(mesh, time, greeting);
            case BREWER -> stir(mesh, time, greeting);
        }

        matrices.push();
        matrices.scale(SIZE, SIZE, SIZE);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - body));
        mesh.draw(matrices, layers, light);
        matrices.pop();
        super.render(keeper, yaw, tickDelta, matrices, layers, light);
    }

    /** A wand held upright, and a cloth that strokes along it. For a guest the cloth is waved. */
    private static void polish(Mesh mesh, float time, float greeting) {
        float stroke = MathHelper.sin(time * 0.16F) * (1.0F - greeting);
        mesh.part("right_arm").turn(0.42F, 0.62F, 0.0F);
        mesh.part("right_hand").turn(1.2F, 0.0F, 0.0F);
        mesh.part("wand").turn(0.0F, 0.0F, 0.16F);
        mesh.part("left_arm").turn(MathHelper.lerp(greeting, 0.86F + 0.16F * stroke, 1.9F), MathHelper.lerp(greeting, -0.68F, 0.1F), 0.0F);
        mesh.part("left_hand").turn(MathHelper.lerp(greeting, 0.98F + 0.1F * stroke, 1.1F), 0.0F, greeting * 0.5F * MathHelper.sin(time * 0.6F));
    }

    /** One hand on the broom and one on the hip. For a guest that hand goes to the brim of the hat. */
    private static void salute(Mesh mesh, float time, float greeting) {
        float grip = 0.18F;
        float bend = 0.62F;
        mesh.part("right_arm").turn(grip, -0.62F, 0.0F);
        mesh.part("right_hand").turn(bend, 0.0F, 0.0F);
        mesh.part("broom").turn(-grip - bend, 0.0F, 0.02F * MathHelper.sin(time * 0.05F));
        mesh.part("broom").move(0.0F, -1.1F, 1.1F);
        mesh.part("left_arm").turn(greeting * 2.1F, greeting * -0.5F, (1.0F - greeting) * -0.62F);
        mesh.part("left_hand").turn(greeting * 1.75F, 0.0F, (1.0F - greeting) * 1.35F);
    }

    /** Round and round goes the ladle. For a guest it is raised. */
    private static void stir(Mesh mesh, float time, float greeting) {
        float still = 1.0F - greeting;
        float around = time * 0.13F;
        float lift = MathHelper.lerp(greeting, 0.55F + 0.13F * MathHelper.sin(around), 1.75F);
        float bend = MathHelper.lerp(greeting, 0.75F, 0.55F);
        mesh.part("right_arm").turn(lift, 0.25F + 0.2F * MathHelper.cos(around) * still, 0.0F);
        mesh.part("right_hand").turn(bend, 0.0F, greeting * 0.35F * MathHelper.sin(time * 0.5F));
        mesh.part("ladle").turn(MathHelper.lerp(greeting, -lift - bend - 1.0F, 0.0F), 0.0F, 0.0F);
        mesh.part("left_arm").turn(0.12F, 0.0F, -0.5F);
        mesh.part("left_hand").turn(0.3F, 0.0F, 1.25F);
    }

    /** Whoever looks at a keeper reads the name. */
    @Override
    protected boolean hasLabel(KeeperEntity keeper) {
        return super.hasLabel(keeper) || keeper == dispatcher.targetedEntity;
    }

    @Override
    public Identifier getTexture(KeeperEntity keeper) {
        return Meshes.get(shape).texture();
    }
}
