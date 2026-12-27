package com.wizardingcraft.client.render.entity.creature;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.entity.creature.PostPuffinEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** On the ground it waddles. In the air it lies flat and beats its wings much faster than seems reasonable. */
public final class PostPuffinRenderer extends CreatureRenderer<PostPuffinEntity> {
    static final float SIZE = 0.95F;
    private static final float WINGBEAT = 1.7F;

    private final ItemRenderer items;

    public PostPuffinRenderer(EntityRendererFactory.Context context) {
        super(context, "post_puffin", SIZE, 0.25F);
        items = context.getItemRenderer();
    }

    @Override
    protected void pose(Mesh mesh, PostPuffinEntity puffin, float tickDelta, float time, float headYaw, float headPitch) {
        boolean flies = puffin.isInAir() && !puffin.isTouchingWater();
        float stride = puffin.limbAnimator.getPos(tickDelta) * 1.3F;
        float speed = Math.min(1.0F, puffin.limbAnimator.getSpeed(tickDelta) * 1.6F);
        if (flies) {
            fly(mesh, time, (float) (puffin.getY() - puffin.prevY));
            mesh.part("head").turn(0.75F + headPitch * 0.5F, headYaw * 0.6F, 0.0F);
        } else {
            stand(mesh, time, puffin.isInSittingPose());
            mesh.part("body").turn(0.0F, 0.0F, 0.17F * speed * sin(stride));
            mesh.part("right_foot").turn(1.1F * speed * cos(stride), 0.0F, 0.0F);
            mesh.part("left_foot").turn(-1.1F * speed * cos(stride), 0.0F, 0.0F);
            mesh.part("head").turn(headPitch, headYaw, headYaw * 0.15F);
        }
        // Every now and then it has something to say.
        float talks = Math.max(0.0F, sin(time * 0.043F + puffin.getId()) - 0.93F) * 14.0F;
        mesh.part("bill_low").turn(puffin.parcel().isEmpty() ? -0.35F * talks * Math.abs(sin(time * 0.9F)) : -0.18F, 0.0F, 0.0F);
    }

    private static void fly(Mesh mesh, float time, float climbs) {
        float beat = sin(time * WINGBEAT);
        mesh.part("body").turn(-0.95F + MathHelper.clamp(climbs, -0.4F, 0.4F) * 1.4F, 0.0F, 0.0F);
        mesh.part("body").move(0.0F, 0.4F * beat, 0.0F);
        mesh.part("right_wing").turn(0.5F, 0.0F, 1.55F + 0.75F * beat);
        mesh.part("left_wing").turn(0.5F, 0.0F, -1.55F - 0.75F * beat);
        mesh.part("right_tip").turn(0.0F, 0.0F, 0.35F * MathHelper.cos(time * WINGBEAT));
        mesh.part("left_tip").turn(0.0F, 0.0F, -0.35F * MathHelper.cos(time * WINGBEAT));
        mesh.part("right_foot").turn(-1.5F, 0.0F, 0.25F);
        mesh.part("left_foot").turn(-1.5F, 0.0F, -0.25F);
        mesh.part("right_foot").move(0.0F, 3.0F, 4.6F);
        mesh.part("left_foot").move(0.0F, 3.0F, 4.6F);
        mesh.part("satchel").turn(0.5F, 0.0F, 0.0F);
    }

    /** Also used for the one on somebody's shoulder. */
    static void stand(Mesh mesh, float time, boolean sits) {
        float breath = sin(time * 0.12F);
        mesh.part("body").move(0.0F, (sits ? -1.3F : 0.0F) + 0.08F * breath, 0.0F);
        mesh.part("right_wing").turn(0.0F, 0.0F, 0.05F + 0.02F * breath);
        mesh.part("left_wing").turn(0.0F, 0.0F, -0.05F - 0.02F * breath);
        mesh.part("tail").turn(0.0F, 0.12F * sin(time * 0.4F) * Math.max(0.0F, sin(time * 0.05F)), 0.0F);
    }

    @Override
    protected void adorn(Mesh mesh, PostPuffinEntity puffin, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        ItemStack parcel = puffin.parcel();
        if (parcel.isEmpty()) {
            return;
        }
        matrices.push();
        mesh.part("bill").applyTo(matrices);
        matrices.translate(0.0F, -0.12F, -0.34F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0F));
        matrices.scale(0.85F, 0.85F, 0.85F);
        items.renderItem(parcel, ModelTransformationMode.GROUND, light, OverlayTexture.DEFAULT_UV, matrices, layers, puffin.getWorld(), puffin.getId());
        matrices.pop();
    }
}
