package com.wizardingcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.wizardingcraft.clockwork.ClockworkStairs;
import com.wizardingcraft.registry.ModAttributes;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives every player the mana attributes. */
@Mixin(PlayerEntity.class)
abstract class PlayerEntityMixin {
    @Inject(method = "createPlayerAttributes", at = @At("RETURN"))
    private static void wizardingcraft$addMana(CallbackInfoReturnable<DefaultAttributeContainer.Builder> cir) {
        ModAttributes.addTo(cir.getReturnValue());
    }

    /** Whoever sneaks may walk on the Clockwork Stair as on any other floor. */
    @ModifyReturnValue(method = "isSpaceAroundPlayerEmpty", at = @At("RETURN"))
    private boolean wizardingcraft$feelForSteps(boolean empty, double offsetX, double offsetZ, float reach) {
        return empty && !ClockworkStairs.hasFloor((PlayerEntity) (Object) this, offsetX, offsetZ, reach);
    }
}
