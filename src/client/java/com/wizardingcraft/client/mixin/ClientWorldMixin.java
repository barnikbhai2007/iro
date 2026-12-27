package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wizardingcraft.client.vfx.LastLightSky;
import com.wizardingcraft.client.vfx.sky.SkyGlide;
import com.wizardingcraft.client.vfx.sky.SkyLook;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LunarWorldView;
import net.minecraft.world.MutableWorldProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets the clock of this client run on from the real hour, and not from the one that {@link LastLightSky} shows, and the sky glide. */
@Mixin(ClientWorld.class)
abstract class ClientWorldMixin implements LunarWorldView {
    @Override
    public float getSkyAngle(float tickDelta) {
        return getDimension().getSkyAngle(SkyGlide.timeShown(getLunarTime(), tickDelta));
    }

    @ModifyReturnValue(method = "getSkyColor", require = 0, at = @At("RETURN"))
    private Vec3d wizardingcraft$colorSky(Vec3d color, Vec3d cameraPos, float tickDelta) {
        return SkyLook.sky((ClientWorld) (Object) this, color, tickDelta);
    }

    @ModifyReturnValue(method = "getCloudsColor", require = 0, at = @At("RETURN"))
    private Vec3d wizardingcraft$colorClouds(Vec3d color, float tickDelta) {
        return SkyLook.clouds((ClientWorld) (Object) this, color, tickDelta);
    }

    @WrapOperation(method = "tickTime",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/MutableWorldProperties;getTimeOfDay()J"))
    private long wizardingcraft$keepTime(MutableWorldProperties properties, Operation<Long> original) {
        return LastLightSky.withoutShift(() -> original.call(properties));
    }
}
