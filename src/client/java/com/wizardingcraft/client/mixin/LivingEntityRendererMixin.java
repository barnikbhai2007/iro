package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.wizardingcraft.client.render.entity.BroomPose;
import com.wizardingcraft.client.render.entity.Disguises;
import com.wizardingcraft.client.render.entity.FrozenPoses;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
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

    /** Whoever wears a Fogweave Mantle sees a hint of themselves. The game draws that by itself, once it believes they may. */
    @ModifyExpressionValue(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;isInvisibleTo(Lnet/minecraft/entity/player/PlayerEntity;)Z"))
    private boolean wizardingcraft$seeOneself(boolean invisible, LivingEntity entity) {
        return invisible && !Disguises.isFaint(entity);
    }

    @WrapWithCondition(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/feature/FeatureRenderer;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/Entity;FFFFFF)V"))
    private boolean wizardingcraft$hideClothes(FeatureRenderer<?, ?> feature, MatrixStack matrices, VertexConsumerProvider layers, int light, Entity entity,
                                               float limbAngle, float limbDistance, float tickDelta, float progress, float headYaw, float headPitch) {
        return !(entity instanceof LivingEntity wearer) || Disguises.shows(feature, wearer);
    }

    @ModifyReturnValue(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;)Z", at = @At("RETURN"))
    private boolean wizardingcraft$hideName(boolean named, LivingEntity entity) {
        return named && !Disguises.isDisguised(entity);
    }

    @Inject(method = "setupTransforms", at = @At("TAIL"))
    private void wizardingcraft$leanWithBroom(LivingEntity entity, MatrixStack matrices, float animationProgress, float bodyYaw,
                                              float tickDelta, float scale, CallbackInfo ci) {
        BroomPose.seat(entity, matrices, tickDelta);
    }
}
