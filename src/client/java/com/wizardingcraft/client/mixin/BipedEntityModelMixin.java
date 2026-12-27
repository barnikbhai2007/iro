package com.wizardingcraft.client.mixin;

import com.wizardingcraft.client.render.entity.BroomPose;
import com.wizardingcraft.client.render.entity.CarryPose;
import com.wizardingcraft.client.render.entity.CastingPose;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Raises the wand arm of anybody who is casting, seats those who ride a broom, and puts the Cinder under an arm. */
@Mixin(BipedEntityModel.class)
abstract class BipedEntityModelMixin {
    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void wizardingcraft$pose(LivingEntity entity, float limbAngle, float limbDistance, float animationProgress,
                                     float headYaw, float headPitch, CallbackInfo ci) {
        BipedEntityModel<?> model = (BipedEntityModel<?>) (Object) this;
        // No time at all has passed for a model that only lends its arm to the first-person view.
        if (animationProgress != 0.0F) {
            BroomPose.sit(entity, model);
            CarryPose.hold(entity, model);
        }
        CastingPose.raiseArm(entity, model);
    }
}
