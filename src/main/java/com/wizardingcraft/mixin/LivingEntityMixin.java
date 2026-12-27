package com.wizardingcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.wizardingcraft.effect.CalmEffect;
import com.wizardingcraft.effect.FairwindEffect;
import com.wizardingcraft.effect.RestraintEffect;
import com.wizardingcraft.house.HousePerks;
import com.wizardingcraft.item.StormPaddleItem;
import com.wizardingcraft.item.artifact.FogweaveMantleItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps anything that is held fast, or beside itself with laughter, from walking, jumping and thinking. This
 * changes the question the game asks rather than the answer creatures give, because some of them answer it
 * without asking their parents.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @ModifyExpressionValue(method = "tickMovement",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;isImmobile()Z"))
    private boolean wizardingcraft$standStill(boolean immobile) {
        return immobile || RestraintEffect.emptiesHead((LivingEntity) (Object) this);
    }

    @ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true)
    private float wizardingcraft$askTheHouses(float amount, DamageSource source) {
        return HousePerks.adjustDamage((LivingEntity) (Object) this, source, FairwindEffect.strengthen(source, amount));
    }

    @ModifyVariable(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z",
            at = @At("HEAD"), argsOnly = true)
    private StatusEffectInstance wizardingcraft$lastLonger(StatusEffectInstance effect) {
        return HousePerks.adjustEffect((LivingEntity) (Object) this, effect);
    }

    @ModifyReturnValue(method = "canHaveStatusEffect", at = @At("RETURN"))
    private boolean wizardingcraft$shrugOff(boolean can, StatusEffectInstance effect) {
        return can && !HousePerks.shrugsOff((LivingEntity) (Object) this, effect);
    }

    /** Nobody goes after somebody they cannot see, and whoever breathed Calmwater goes after nobody at all. */
    @ModifyReturnValue(method = "canTarget(Lnet/minecraft/entity/LivingEntity;)Z", at = @At("RETURN"))
    private boolean wizardingcraft$letBe(boolean can, LivingEntity target) {
        return can && !FogweaveMantleItem.hides(target) && !CalmEffect.soothes((LivingEntity) (Object) this);
    }

    /** A Storm Paddle hits whatever Thunderhead is near, wherever exactly the player aims. */
    @Inject(method = "swingHand(Lnet/minecraft/util/Hand;Z)V", at = @At("HEAD"))
    private void wizardingcraft$swingPaddle(Hand hand, boolean fromServerPlayer, CallbackInfo ci) {
        if (hand == Hand.MAIN_HAND && (Object) this instanceof ServerPlayerEntity player) {
            StormPaddleItem.swing(player);
        }
    }
}
