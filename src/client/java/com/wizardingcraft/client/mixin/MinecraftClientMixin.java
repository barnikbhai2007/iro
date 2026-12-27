package com.wizardingcraft.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wizardingcraft.spell.SpellFocus;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps the wand up. The game lowers whatever was just used and raises it again, which would hide the spell. */
@Mixin(MinecraftClient.class)
abstract class MinecraftClientMixin {
    @Shadow
    public @Nullable ClientPlayerEntity player;

    @WrapOperation(method = "doItemUse",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/HeldItemRenderer;resetEquipProgress(Lnet/minecraft/util/Hand;)V"))
    private void wizardingcraft$keepWandUp(HeldItemRenderer renderer, Hand hand, Operation<Void> original) {
        if (player == null || !(player.getStackInHand(hand).getItem() instanceof SpellFocus)) {
            original.call(renderer, hand);
        }
    }
}
