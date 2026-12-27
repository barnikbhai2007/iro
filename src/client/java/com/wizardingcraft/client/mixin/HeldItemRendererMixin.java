package com.wizardingcraft.client.mixin;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.client.render.entity.CarryPose;
import com.wizardingcraft.client.render.entity.CastingPose;
import com.wizardingcraft.client.state.TelescopeView;
import com.wizardingcraft.client.vfx.WandTip;
import com.wizardingcraft.galeball.Carrying;
import com.wizardingcraft.spell.SpellFocus;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Points a casting wand ahead, notes where its tip is on the screen, tucks the Cinder away, and leaves a free hand to the broom. */
@Mixin(HeldItemRenderer.class)
abstract class HeldItemRendererMixin {
    @Inject(method = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V",
            at = @At("HEAD"))
    private void wizardingcraft$beginHand(float tickDelta, MatrixStack matrices, VertexConsumerProvider.Immediate vertexConsumers,
                                          ClientPlayerEntity player, int light, CallbackInfo ci) {
        WandTip.beginFirstPerson(matrices.peek().getPositionMatrix());
    }

    @Shadow
    public abstract void renderItem(LivingEntity entity, ItemStack stack, ModelTransformationMode mode, boolean leftHanded,
                                    MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light);

    /** The Cinder is a handful, so it is not held like other things. */
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void wizardingcraft$presentCinder(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item,
                                              float equipProgress, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (Carrying.isCinder(item) && !player.isUsingSpyglass()) {
            ci.cancel();
            matrices.push();
            CarryPose.present(player, hand, equipProgress, swingProgress, tickDelta, matrices);
            boolean leftHanded = (player.getMainArm() == Arm.LEFT) == (hand == Hand.MAIN_HAND);
            renderItem(player, item, ModelTransformationMode.GROUND, leftHanded, matrices, vertexConsumers, light);
            matrices.pop();
        }
    }

    /** A free hand holds on to the broomstick, and is drawn there. At a telescope both hands are on the tube. */
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void wizardingcraft$holdOn(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item,
                                       float equipProgress, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (TelescopeView.isOpen() || item.isEmpty() && swingProgress == 0.0F && player.getVehicle() instanceof BroomEntity) {
            ci.cancel();
        }
    }

    @Inject(method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"))
    private void wizardingcraft$holdItem(LivingEntity entity, ItemStack stack, ModelTransformationMode mode, boolean leftHanded,
                                         MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (stack.getItem() instanceof SpellFocus) {
            // The caller puts its matrices back afterwards, so what is changed here only moves this item.
            CastingPose.turnWand(entity, mode, leftHanded, matrices);
            WandTip.note(entity, stack, mode, leftHanded, matrices);
        } else if (Carrying.isCinder(stack)) {
            CarryPose.tuck(entity, mode, leftHanded, matrices);
        }
    }
}
