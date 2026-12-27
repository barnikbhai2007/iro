package com.wizardingcraft.client.mixin;

import com.wizardingcraft.client.vfx.CameraShake;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turns the finished camera by the current shake, before anything is culled or drawn with it. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    private float yaw;

    @Shadow
    private float pitch;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    private void wizardingcraft$shake(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView,
                                      float tickDelta, CallbackInfo ci) {
        if (CameraShake.isActive()) {
            setRotation(yaw + CameraShake.yaw(tickDelta), pitch + CameraShake.pitch(tickDelta));
        }
    }
}
