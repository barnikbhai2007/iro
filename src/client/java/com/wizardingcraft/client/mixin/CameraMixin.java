package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.wizardingcraft.client.state.BroomCamera;
import com.wizardingcraft.client.state.TelescopeView;
import com.wizardingcraft.client.vfx.CameraShake;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turns the finished camera by the current shake, before anything is culled or drawn with it, and stands back from a broom. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    private float yaw;

    @Shadow
    private float pitch;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPos(Vec3d pos);

    @Inject(method = "update", at = @At("TAIL"))
    private void wizardingcraft$shake(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView,
                                      float tickDelta, CallbackInfo ci) {
        if (TelescopeView.isOpen()) {
            setPos(TelescopeView.lens());
        }
        if (CameraShake.isActive()) {
            setRotation(yaw + CameraShake.yaw(tickDelta), pitch + CameraShake.pitch(tickDelta));
        }
    }

    @ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;clipToSpace(F)F"))
    private float wizardingcraft$standBack(float distance, @Local(argsOnly = true) float tickDelta) {
        return distance * BroomCamera.distance(tickDelta);
    }
}
