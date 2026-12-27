package com.wizardingcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.wizardingcraft.clockwork.ClockworkStairs;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayNetworkHandler.class)
abstract class ServerPlayNetworkHandlerMixin {
    /** Standing on a turning stair is not flying. The player's game may be a moment ahead, so the steps count as wider here. */
    @ModifyReturnValue(method = "isEntityOnAir", at = @At("RETURN"))
    private boolean wizardingcraft$standOnStairs(boolean onAir, Entity entity) {
        return onAir && !ClockworkStairs.isUnder(entity, 1.5);
    }
}
