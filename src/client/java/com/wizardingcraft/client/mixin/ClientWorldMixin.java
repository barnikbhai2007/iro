package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wizardingcraft.client.vfx.LastLightSky;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.MutableWorldProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets the clock of this client run on from the real hour, and not from the one that {@link LastLightSky} shows. */
@Mixin(ClientWorld.class)
abstract class ClientWorldMixin {
    @WrapOperation(method = "tickTime",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/MutableWorldProperties;getTimeOfDay()J"))
    private long wizardingcraft$keepTime(MutableWorldProperties properties, Operation<Long> original) {
        return LastLightSky.withoutShift(() -> original.call(properties));
    }
}
