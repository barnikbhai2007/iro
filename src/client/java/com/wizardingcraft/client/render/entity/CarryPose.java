package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.galeball.Carrying;
import com.wizardingcraft.galeball.CinderFlight;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Vector3f;

/** How somebody carries the Cinder: tucked under their arm, until they wind up to throw it. */
public final class CarryPose {
    /** Outwards and a little back, to make room for the ball. In radians. */
    private static final float ARM_OUT = 0.42F;
    private static final float ARM_BACK = 0.16F;

    /** From the palm to the crook of the arm, in blocks: towards the body, back, and up. */
    private static final float INWARDS = 3.4F / 16.0F;
    private static final float BACKWARDS = 2.6F / 16.0F;
    private static final float UPWARDS = 3.6F / 16.0F;
    private static final float BIGGER = 1.25F;

    /** Where the ball is seen from one's own eyes: to the right, up, and behind, in blocks. First as it is carried, then wound up. */
    private static final Vector3f CARRIED = new Vector3f(0.66F, -0.62F, -0.92F);
    private static final Vector3f WOUND_UP = new Vector3f(0.66F, -0.17F, -0.86F);
    private static final float IN_VIEW = 0.86F;
    private static final float TREMBLES = 0.007F;

    private CarryPose() {
    }

    /** Puts the ball in front of one's own eyes: low at the side, and up over the shoulder to throw it. */
    public static void present(LivingEntity carrier, Hand hand, float equipProgress, float swingProgress, float tickDelta, MatrixStack matrices) {
        float power = 0.0F;
        float shiver = 0.0F;
        if (carrier.isUsingItem() && carrier.getActiveHand() == hand) {
            float ticks = carrier.getItemUseTime() + tickDelta;
            power = Ease.smooth(0.0F, 7.0F, ticks) * (0.55F + 0.45F * CinderFlight.powerAfter(ticks));
            shiver = ticks < CinderFlight.FULL_CHARGE_TICKS ? 0.0F : TREMBLES * MathHelper.sin(ticks * 2.6F);
        }
        float side = isRight(carrier, hand) ? 1.0F : -1.0F;
        Vector3f place = new Vector3f(CARRIED).lerp(WOUND_UP, power);
        float thrust = MathHelper.sin(MathHelper.sqrt(swingProgress) * MathHelper.PI);
        matrices.translate(side * (place.x - 0.3F * thrust) + shiver, place.y - 0.6F * equipProgress + 0.2F * thrust, place.z - 0.35F * thrust);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(16.0F + 58.0F * power));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (26.0F - 14.0F * power)));
        matrices.scale(IN_VIEW, IN_VIEW, IN_VIEW);
    }

    /** Lets the arm hang around the ball. */
    public static void hold(LivingEntity carrier, BipedEntityModel<?> model) {
        for (Hand hand : Hand.values()) {
            if (isTucked(carrier, hand) && model.handSwingProgress <= 0.0F) {
                boolean right = isRight(carrier, hand);
                ModelPart arm = right ? model.rightArm : model.leftArm;
                arm.pitch = ARM_BACK;
                arm.yaw = 0.0F;
                arm.roll = right ? ARM_OUT : -ARM_OUT;
            }
        }
    }

    /** Moves the ball from the palm to under the arm. The matrices have the palm in the origin. */
    public static void tuck(LivingEntity carrier, ModelTransformationMode mode, boolean leftHanded, MatrixStack matrices) {
        Hand hand = isRight(carrier, Hand.MAIN_HAND) == leftHanded ? Hand.OFF_HAND : Hand.MAIN_HAND;
        boolean isSeenFromOutside = mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND;
        if (isSeenFromOutside && isTucked(carrier, hand) && !carrier.handSwinging) {
            matrices.translate(leftHanded ? INWARDS : -INWARDS, -BACKWARDS, UPWARDS);
            matrices.scale(BIGGER, BIGGER, BIGGER);
        }
    }

    private static boolean isTucked(LivingEntity carrier, Hand hand) {
        ItemStack stack = carrier.getStackInHand(hand);
        return Carrying.isCinder(stack) && !(carrier.isUsingItem() && carrier.getActiveHand() == hand);
    }

    private static boolean isRight(LivingEntity carrier, Hand hand) {
        return (carrier.getMainArm() == Arm.RIGHT) == (hand == Hand.MAIN_HAND);
    }
}
