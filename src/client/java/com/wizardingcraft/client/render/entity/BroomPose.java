package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.broom.BroomEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** How riders sit on their brooms. Broom and rider turn about the same point of the stick, so they stay together. */
public final class BroomPose {
    /** Blocks above a rider's feet: the stick they sit on, and their hips. */
    private static final double SHAFT = BroomEntity.SHAFT_HEIGHT - (BroomEntity.SEAT_HEIGHT - 0.6);
    private static final double HIPS = 0.70;

    /** How far a rider bends down over the stick, in degrees: hovering, and at full speed. */
    private static final float UPRIGHT = 21.0F;
    private static final float LOW = 52.0F;
    /** From straight down to where the feet point behind them. */
    private static final float LEGS_HOVERING = 30.0F;
    private static final float LEGS_RACING = 66.0F;
    private static final float LEGS_APART = 0.11F;
    /** From straight down to where the hands hold the stick in front of them. */
    private static final float GRIP_HOVERING = 19.0F;
    private static final float GRIP_RACING = 26.0F;
    private static final float ARMS_TOGETHER = 0.34F;
    private static final float PLAYER_SIZE = 0.9375F;
    /** How much of a lean the head makes up for. */
    private static final float LEVEL_HEAD = 0.6F;

    /** Heads that were tilted and not straightened since. Riders and walkers share their models. */
    private static final Set<ModelPart> TILTED = Collections.newSetFromMap(new WeakHashMap<>());

    private BroomPose() {
    }

    /** Tilts matrices that face north and have the stick in their origin. */
    static void tilt(MatrixStack matrices, BroomEntity broom, float tickDelta) {
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-broom.pitch(tickDelta)));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-broom.roll(tickDelta)));
    }

    /** Degrees that a rider bends down over the stick. */
    public static float lean(BroomEntity broom, float tickDelta) {
        return MathHelper.lerp(Math.min(1.15F, broom.rush(tickDelta)), UPRIGHT, LOW);
    }

    /** Moves a rider along with the broom. The matrices have their feet in the origin and face where their body does. */
    public static void seat(LivingEntity rider, MatrixStack matrices, float tickDelta) {
        if (!(rider.getVehicle() instanceof BroomEntity broom)) {
            return;
        }
        matrices.translate(0.0, SHAFT + broom.bob(tickDelta), 0.0);
        tilt(matrices, broom, tickDelta);
        matrices.translate(0.0, HIPS - SHAFT, 0.0);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-lean(broom, tickDelta)));
        matrices.translate(0.0, -HIPS, 0.0);
    }

    /** Hands on the stick, feet behind, and the head up to see where it goes. */
    public static void sit(LivingEntity rider, BipedEntityModel<?> model) {
        if (!(rider.getVehicle() instanceof BroomEntity broom)) {
            if (!TILTED.isEmpty() && TILTED.remove(model.head)) {
                model.head.roll = 0.0F;
                model.hat.roll = 0.0F;
            }
            return;
        }
        TILTED.add(model.head);
        float tickDelta = MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false);
        float rush = Math.min(1.0F, broom.rush(tickDelta));
        float lean = lean(broom, tickDelta);
        float look = MathHelper.lerp(tickDelta, rider.prevPitch, rider.getPitch());
        model.head.pitch = radians(MathHelper.clamp(look - broom.pitch(tickDelta) - lean, -88.0F, 50.0F));
        model.head.roll = radians(broom.roll(tickDelta) * LEVEL_HEAD);
        model.hat.copyTransform(model.head);

        float legs = radians(MathHelper.lerp(rush, LEGS_HOVERING, LEGS_RACING) - lean);
        // At speed the feet trail a little in the wind.
        float flutter = 0.05F * rush * MathHelper.sin((rider.age + tickDelta) * 0.9F);
        place(model.rightLeg, legs + flutter, 0.0F, LEGS_APART);
        place(model.leftLeg, legs - flutter, 0.0F, -LEGS_APART);

        float arms = -radians(MathHelper.lerp(rush, GRIP_HOVERING, GRIP_RACING) + lean);
        boolean right = rider.getMainArm() == Arm.RIGHT;
        if (isFree(rider, true, model)) {
            grip(right ? model.rightArm : model.leftArm, arms, right);
        }
        if (isFree(rider, false, model)) {
            grip(right ? model.leftArm : model.rightArm, arms, !right);
        }
    }

    /**
     * Draws only the hands of a rider, for the first-person view, where the game leaves out all of them.
     * The matrices have the bottom of the broom in the origin.
     */
    static void drawHands(AbstractClientPlayerEntity rider, BroomEntity broom, PlayerEntityModel<AbstractClientPlayerEntity> model,
                          MatrixStack matrices, VertexConsumerProvider layers, int light, float tickDelta) {
        model.handSwingProgress = rider.getHandSwingProgress(tickDelta);
        model.sneaking = false;
        model.leaningPitch = 0.0F;
        model.setAngles(rider, 0.0F, 0.0F, rider.age + tickDelta, 0.0F, 0.0F);
        matrices.push();
        matrices.translate(0.0, BroomEntity.SEAT_HEIGHT - 0.6, 0.0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - broom.yaw(tickDelta)));
        seat(rider, matrices, tickDelta);
        matrices.scale(-PLAYER_SIZE, -PLAYER_SIZE, PLAYER_SIZE);
        matrices.translate(0.0F, -1.501F, 0.0F);
        boolean right = rider.getMainArm() == Arm.RIGHT;
        if (isFree(rider, right, model)) {
            drawArm(rider, model.rightArm, model.rightSleeve, PlayerModelPart.RIGHT_SLEEVE, matrices, layers, light);
        }
        if (isFree(rider, !right, model)) {
            drawArm(rider, model.leftArm, model.leftSleeve, PlayerModelPart.LEFT_SLEEVE, matrices, layers, light);
        }
        matrices.pop();
    }

    private static void drawArm(AbstractClientPlayerEntity rider, ModelPart arm, ModelPart sleeve, PlayerModelPart part,
                                MatrixStack matrices, VertexConsumerProvider layers, int light) {
        Identifier skin = rider.getSkinTextures().texture();
        arm.visible = true;
        arm.render(matrices, layers.getBuffer(RenderLayer.getEntitySolid(skin)), light, OverlayTexture.DEFAULT_UV);
        sleeve.visible = rider.isPartVisible(part);
        sleeve.render(matrices, layers.getBuffer(RenderLayer.getEntityTranslucent(skin)), light, OverlayTexture.DEFAULT_UV);
    }

    /** Whether a hand has nothing better to do than to hold on. */
    private static boolean isFree(LivingEntity rider, boolean main, BipedEntityModel<?> model) {
        boolean swings = model.handSwingProgress > 0.0F && (rider.preferredHand == Hand.MAIN_HAND) == main;
        return !swings && (main ? rider.getMainHandStack() : rider.getOffHandStack()).isEmpty();
    }

    private static void grip(ModelPart arm, float pitch, boolean right) {
        place(arm, pitch, right ? -ARMS_TOGETHER : ARMS_TOGETHER, 0.0F);
    }

    private static void place(ModelPart part, float pitch, float yaw, float roll) {
        part.pitch = pitch;
        part.yaw = yaw;
        part.roll = roll;
    }

    private static float radians(float degrees) {
        return degrees * MathHelper.RADIANS_PER_DEGREE;
    }
}
