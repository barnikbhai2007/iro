package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.wizardingcraft.client.state.BroomCamera;
import com.wizardingcraft.client.state.TelescopeView;
import com.wizardingcraft.client.vfx.CameraShake;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the roll of shakes and of flying next to vanilla's own hurt tilt, since the camera itself cannot roll. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    // HEAD, because the vanilla method returns early whenever the player has not just been hurt.
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"))
    private void wizardingcraft$roll(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (CameraShake.isActive()) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(CameraShake.roll(tickDelta)));
        }
        float lean = BroomCamera.roll(tickDelta);
        if (Math.abs(lean) > 0.01F) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(lean));
        }
    }

    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private double wizardingcraft$widenWithSpeed(double fov, Camera camera, float tickDelta, boolean changingFov) {
        return changingFov ? Math.min(150.0, fov * BroomCamera.width(tickDelta) * TelescopeView.width(tickDelta)) : fov;
    }
}
