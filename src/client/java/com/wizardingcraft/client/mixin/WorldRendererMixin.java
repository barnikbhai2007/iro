package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.client.vfx.sky.NightSky;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the {@link NightSky}, and shows brooms that are faster than the world around them can be drawn. */
@Mixin(WorldRenderer.class)
abstract class WorldRendererMixin {
    @Shadow
    private @Nullable ClientWorld world;

    /** Behind the stars of the game, with the sky turned as far as it is for them. */
    @Inject(method = "renderSky", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;getStarBrightness(F)F"))
    private void wizardingcraft$lightNightSky(Matrix4f view, Matrix4f projection, float tickDelta, Camera camera, boolean thickFog, Runnable fogCallback,
            CallbackInfo ci, @Local MatrixStack matrices) {
        NightSky.render(matrices.peek().getPositionMatrix(), projection, world, tickDelta);
    }

    // The game leaves out whoever is in a part of the world that it has yet to draw. Not required, because other mods may draw entities in a way of their own.
    @ModifyExpressionValue(method = "render", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/WorldRenderer;isRenderingReady(Lnet/minecraft/util/math/BlockPos;)Z"))
    private boolean wizardingcraft$showFastBrooms(boolean ready, @Local Entity entity) {
        return ready || entity.getRootVehicle() instanceof BroomEntity;
    }
}
