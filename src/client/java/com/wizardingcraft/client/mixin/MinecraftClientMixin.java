package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wizardingcraft.client.input.BallReach;
import com.wizardingcraft.spell.SpellFocus;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets a player grab a ball before anything else, and keeps the wand up. */
@Mixin(MinecraftClient.class)
abstract class MinecraftClientMixin {
    /** As long as the game itself waits before it does the same again while the key is held. */
    @Unique
    private static final int wizardingcraft$PAUSE = 4;

    @Shadow
    public @Nullable ClientPlayerEntity player;

    @Shadow
    private int itemUseCooldown;

    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void wizardingcraft$grabBall(CallbackInfo ci) {
        if (player != null && BallReach.grab(player)) {
            itemUseCooldown = wizardingcraft$PAUSE;
            ci.cancel();
        }
    }

    // The game lowers whatever was just used and raises it again, which would hide the spell.

    @WrapOperation(method = "doItemUse",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/HeldItemRenderer;resetEquipProgress(Lnet/minecraft/util/Hand;)V"))
    private void wizardingcraft$keepWandUp(HeldItemRenderer renderer, Hand hand, Operation<Void> original) {
        if (player == null || !(player.getStackInHand(hand).getItem() instanceof SpellFocus)) {
            original.call(renderer, hand);
        }
    }
}
