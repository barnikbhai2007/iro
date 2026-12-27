package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wizardingcraft.client.input.SpellWheel;
import com.wizardingcraft.client.input.WandInput;
import com.wizardingcraft.client.state.TelescopeView;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lends the mouse to the spell wheel while it is open, and the mouse wheel to spells that can use it. */
@Mixin(Mouse.class)
abstract class MouseMixin {
    @Shadow
    @Final
    private MinecraftClient client;

    @Shadow
    private double cursorDeltaX;

    @Shadow
    private double cursorDeltaY;

    @Inject(method = "updateMouse", at = @At("HEAD"), cancellable = true)
    private void wizardingcraft$pointInWheel(double timeDelta, CallbackInfo ci) {
        double scale = client.getWindow().getScaleFactor();
        if (SpellWheel.movePointer(cursorDeltaX / scale, cursorDeltaY / scale)) {
            ci.cancel();
        }
        cursorDeltaX *= TelescopeView.steadies();
        cursorDeltaY *= TelescopeView.steadies();
    }

    @WrapOperation(method = "onMouseScroll",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerInventory;scrollInHotbar(D)V"))
    private void wizardingcraft$scrollSpell(PlayerInventory inventory, double steps, Operation<Void> original) {
        if (!TelescopeView.scroll(steps) && !WandInput.scroll(client, (int) Math.signum(steps))) {
            original.call(inventory, steps);
        }
    }
}
