package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.entity.galeball.BallEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Draws the Cinder and the Straystar with the models of their items, rolling along the way they fly. */
public final class BallRenderer<T extends BallEntity> extends EntityRenderer<T> {
    /** So that it does not only roll head over heels. */
    private static final float ALSO_SPINS = 0.35F;
    private static final int FRESH = 3;
    private static final double TOO_CLOSE = 2.6;

    private final ItemRenderer items;
    private final ItemStack stack;
    private final float size;
    private final boolean shines;

    /** @param shines whether it is as bright at night as it is by day */
    public BallRenderer(EntityRendererFactory.Context context, Item item, float size, boolean shines) {
        super(context);
        this.items = context.getItemRenderer();
        this.stack = new ItemStack(item);
        this.size = size;
        this.shines = shines;
        shadowRadius = size * 0.35F;
    }

    @Override
    public void render(T ball, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        if (ball.age < FRESH && dispatcher.camera.getPos().squaredDistanceTo(ball.getPos()) < TOO_CLOSE * TOO_CLOSE) {
            // It has only just left the hand of whoever is watching, and would fill the whole screen.
            return;
        }
        float rolled = ball.rolled(tickDelta);
        matrices.push();
        matrices.translate(0.0F, ball.getHeight() / 2.0F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-ball.rollsTowards()));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rolled));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rolled * ALSO_SPINS));
        matrices.scale(size, size, size);
        items.renderItem(stack, ModelTransformationMode.NONE, shines ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light, OverlayTexture.DEFAULT_UV,
                matrices, layers, ball.getWorld(), ball.getId());
        matrices.pop();
        super.render(ball, yaw, tickDelta, matrices, layers, light);
    }

    @Override
    public Identifier getTexture(T ball) {
        return PlayerScreenHandler.BLOCK_ATLAS_TEXTURE;
    }
}
