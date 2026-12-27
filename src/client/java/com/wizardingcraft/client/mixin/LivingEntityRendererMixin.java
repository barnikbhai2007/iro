package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.wizardingcraft.client.render.entity.BroomPose;
import com.wizardingcraft.client.render.entity.FrozenPoses;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops the clock that creatures breathe, sway and flap by, for those under Stonestill, and lets riders lean with their brooms. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @ModifyReturnValue(method = "getAnimationProgress", at = @At("RETURN"))
    private float wizardingcraft$holdBreath(float progress, LivingEntity entity, float tickDelta) {
        return FrozenPoses.progressOf(entity, progress);
    }

    @Inject(method = "setupTransforms", at = @At("TAIL"))
    private void wizardingcraft$leanWithBroom(LivingEntity entity, MatrixStack matrices, float animationProgress, float bodyYaw,
                                              float tickDelta, float scale, CallbackInfo ci) {
        BroomPose.seat(entity, matrices, tickDelta);
    }
}
