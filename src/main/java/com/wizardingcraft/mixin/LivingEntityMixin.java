package com.wizardingcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.wizardingcraft.effect.StonestillEffect;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps anything under Stonestill from walking, jumping and thinking. This changes the question the game
 * asks rather than the answer creatures give, because some of them answer it without asking their parents.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @ModifyExpressionValue(method = "tickMovement",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;isImmobile()Z"))
    private boolean wizardingcraft$standStill(boolean immobile) {
        return immobile || StonestillEffect.holds((LivingEntity) (Object) this);
    }
}
