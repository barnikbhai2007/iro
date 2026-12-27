package com.wizardingcraft.client.mixin;

import com.wizardingcraft.client.vfx.CameraShake;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds shake roll next to vanilla's own hurt tilt, since the camera itself cannot roll. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    // HEAD, because the vanilla method returns early whenever the player has not just been hurt.
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"))
    private void wizardingcraft$roll(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (CameraShake.isActive()) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(CameraShake.roll(tickDelta)));
        }
    }
}
