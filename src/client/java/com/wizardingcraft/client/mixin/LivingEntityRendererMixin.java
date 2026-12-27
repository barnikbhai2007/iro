package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.wizardingcraft.client.render.entity.FrozenPoses;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Stops the clock that creatures breathe, sway and flap by, for those under Stonestill. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @ModifyReturnValue(method = "getAnimationProgress", at = @At("RETURN"))
    private float wizardingcraft$holdBreath(float progress, LivingEntity entity, float tickDelta) {
        return FrozenPoses.progressOf(entity, progress);
    }
}
