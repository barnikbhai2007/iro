package com.wizardingcraft.client.render.entity.creature;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.registry.ModEntities;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;

/** A Post Puffin that sits on a player's shoulder and looks where they look. */
public final class PuffinOnShoulderFeature<T extends PlayerEntity> extends FeatureRenderer<T, PlayerEntityModel<T>> {
    private static final float SHOULDER = 0.36F;
    private static final float SMALL = 0.8F;
    private static final float SNEAKS = 0.2F;

    public PuffinOnShoulderFeature(FeatureRendererContext<T, PlayerEntityModel<T>> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider layers, int light, T player, float limbAngle, float limbDistance, float tickDelta,
                       float animationProgress, float headYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        draw(player.getShoulderEntityLeft(), 1.0F, matrices, layers, light, player, limbAngle, limbDistance, animationProgress, headYaw, headPitch);
        draw(player.getShoulderEntityRight(), -1.0F, matrices, layers, light, player, limbAngle, limbDistance, animationProgress, headYaw, headPitch);
    }

    private void draw(NbtCompound bird, float side, MatrixStack matrices, VertexConsumerProvider layers, int light, T player, float limbAngle, float limbDistance,
                      float time, float headYaw, float headPitch) {
        if (EntityType.get(bird.getString("id")).filter(type -> type == ModEntities.POST_PUFFIN).isEmpty()) {
            return;
        }
        Mesh mesh = Meshes.get("post_puffin").rest();
        PostPuffinRenderer.stand(mesh, time + side * 40.0F, true);
        float radians = MathHelper.RADIANS_PER_DEGREE;
        mesh.part("body").turn(0.0F, 0.0F, 0.08F * Math.min(1.0F, limbDistance) * MathHelper.cos(limbAngle * 0.66F));
        mesh.part("head").turn(-headPitch * radians * 0.7F, -headYaw * radians * 0.8F, 0.12F * MathHelper.sin(time * 0.06F));
        matrices.push();
        matrices.translate(side * SHOULDER, player.isInSneakingPose() ? SNEAKS : 0.0F, 0.0F);
        matrices.scale(-SMALL, -SMALL, SMALL);
        mesh.draw(matrices, layers, light);
        matrices.pop();
    }
}
