package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.wizardingcraft.broom.BroomEntity;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game leaves out whoever is in a part of the world that it has yet to draw. A fast broom is often ahead of it. */
@Mixin(WorldRenderer.class)
abstract class WorldRendererMixin {
    // Not required, because other mods may draw entities in a way of their own.
    @ModifyExpressionValue(method = "render", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/WorldRenderer;isRenderingReady(Lnet/minecraft/util/math/BlockPos;)Z"))
    private boolean wizardingcraft$showFastBrooms(boolean ready, @Local Entity entity) {
        return ready || entity.getRootVehicle() instanceof BroomEntity;
    }
}
