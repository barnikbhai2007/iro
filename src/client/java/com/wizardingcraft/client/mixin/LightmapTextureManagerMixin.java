package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wizardingcraft.client.vfx.sky.SkyLook;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.texture.NativeImage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The light on everything goes along with the {@link SkyLook sky}. */
@Mixin(LightmapTextureManager.class)
abstract class LightmapTextureManagerMixin {
    @WrapOperation(method = "update", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/texture/NativeImage;setColor(III)V"))
    private void wizardingcraft$colorLight(NativeImage lights, int block, int sky, int color, Operation<Void> original) {
        original.call(lights, block, sky, SkyLook.light(sky, color));
    }
}
