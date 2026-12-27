package com.wizardingcraft.client.mixin;

import com.wizardingcraft.client.render.entity.CastingPose;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Raises the wand arm of anybody who is casting. */
@Mixin(BipedEntityModel.class)
abstract class BipedEntityModelMixin {
    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void wizardingcraft$raiseWandArm(LivingEntity entity, float limbAngle, float limbDistance, float animationProgress,
                                             float headYaw, float headPitch, CallbackInfo ci) {
        CastingPose.raiseArm(entity, (BipedEntityModel<?>) (Object) this);
    }
}
