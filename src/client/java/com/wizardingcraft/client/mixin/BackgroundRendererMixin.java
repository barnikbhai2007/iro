package com.wizardingcraft.client.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.wizardingcraft.client.vfx.sky.SkyLook;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The haze far away goes along with the {@link SkyLook sky}. */
@Mixin(BackgroundRenderer.class)
abstract class BackgroundRendererMixin {
    @Shadow
    private static float red;
    @Shadow
    private static float green;
    @Shadow
    private static float blue;

    @Inject(method = "render", require = 0, at = @At("TAIL"))
    private static void wizardingcraft$colorHaze(Camera camera, float tickDelta, ClientWorld world, int viewDistance, float skyDarkness, CallbackInfo ci) {
        if (camera.getSubmersionType() == CameraSubmersionType.NONE) {
            Vec3d haze = SkyLook.haze(world, new Vec3d(red, green, blue), tickDelta);
            red = (float) haze.x;
            green = (float) haze.y;
            blue = (float) haze.z;
            RenderSystem.clearColor(red, green, blue, 0.0F);
        }
    }
}
