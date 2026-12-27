package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.registry.ModItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

import java.util.EnumMap;
import java.util.Map;

/** Draws a broom with the same model that its item has. */
public final class BroomRenderer extends EntityRenderer<BroomEntity> {
    private static final float SIZE = 0.92F;

    private final ItemRenderer items;
    private final Map<BroomKind, ItemStack> stacks = new EnumMap<>(BroomKind.class);

    public BroomRenderer(EntityRendererFactory.Context context) {
        super(context);
        items = context.getItemRenderer();
        shadowRadius = 0.45F;
        ModItems.BROOMS.forEach((kind, item) -> stacks.put(kind, new ItemStack(item)));
    }

    @Override
    public void render(BroomEntity broom, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        matrices.push();
        matrices.translate(0.0, BroomEntity.SHAFT_HEIGHT + broom.bob(tickDelta), 0.0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - broom.yaw(tickDelta)));
        BroomPose.tilt(matrices, broom, tickDelta);
        matrices.scale(SIZE, SIZE, SIZE);
        items.renderItem(stacks.get(broom.kind()), ModelTransformationMode.NONE, light, OverlayTexture.DEFAULT_UV, matrices, layers,
                broom.getWorld(), broom.getId());
        matrices.pop();
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player != null && player.getVehicle() == broom && client.getCameraEntity() == player && client.options.getPerspective().isFirstPerson()
                && !player.isInvisible() && dispatcher.getRenderer(player) instanceof PlayerEntityRenderer renderer) {
            BroomPose.drawHands(player, broom, renderer.getModel(), matrices, layers, light, tickDelta);
        }
        super.render(broom, yaw, tickDelta, matrices, layers, light);
    }

    @Override
    public Identifier getTexture(BroomEntity broom) {
        return PlayerScreenHandler.BLOCK_ATLAS_TEXTURE;
    }
}
