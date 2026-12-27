package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.galeball.Carrying;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;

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

    private CarryPose() {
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
