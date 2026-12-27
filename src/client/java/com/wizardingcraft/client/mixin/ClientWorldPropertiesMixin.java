package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.wizardingcraft.client.vfx.LastLightSky;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shows the hour of the Last Light to everything that asks this client what time it is. */
@Mixin(ClientWorld.Properties.class)
abstract class ClientWorldPropertiesMixin {
    @ModifyReturnValue(method = "getTimeOfDay", at = @At("RETURN"))
    private long wizardingcraft$showLastLight(long time) {
        return time + LastLightSky.shift(time);
    }
}
