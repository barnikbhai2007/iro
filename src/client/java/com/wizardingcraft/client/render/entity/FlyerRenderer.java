package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.entity.galeball.FlyerEntity;
import com.wizardingcraft.house.House;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel.ArmPose;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

import java.util.EnumMap;
import java.util.Map;
import java.util.stream.IntStream;

/** Draws the computer players with the body of an ordinary player, in the jersey and cloak of their House. */
public final class FlyerRenderer extends LivingEntityRenderer<FlyerEntity, PlayerEntityModel<FlyerEntity>> {
    /** The game draws players this big. */
    private static final float SIZE = 0.9375F;

    private final Map<House, Identifier[]> skins = new EnumMap<>(House.class);

    public FlyerRenderer(EntityRendererFactory.Context context) {
        super(context, new PlayerEntityModel<>(context.getPart(EntityModelLayers.PLAYER), false), 0.5F);
        addFeature(new HeldItemFeatureRenderer<>(this, context.getHeldItemRenderer()));
        addFeature(new RiderCloakFeature<>(this, FlyerEntity::house));
        for (House house : House.values()) {
            skins.put(house, IntStream.range(0, FlyerEntity.FACES)
                    .mapToObj(face -> WizardingCraft.id("textures/entity/flyer/" + house.asString() + "_" + face + ".png")).toArray(Identifier[]::new));
        }
    }

    @Override
    public void render(FlyerEntity flyer, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        model.rightArmPose = poseWith(flyer.getMainHandStack());
        model.leftArmPose = poseWith(flyer.getOffHandStack());
        super.render(flyer, yaw, tickDelta, matrices, layers, light);
    }

    private static ArmPose poseWith(ItemStack held) {
        return held.isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
    }

    @Override
    protected void scale(FlyerEntity flyer, MatrixStack matrices, float tickDelta) {
        matrices.scale(SIZE, SIZE, SIZE);
    }

    @Override
    public Identifier getTexture(FlyerEntity flyer) {
        return skins.get(flyer.house())[flyer.face()];
    }
}
