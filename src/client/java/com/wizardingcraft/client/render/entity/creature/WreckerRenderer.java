package com.wizardingcraft.client.render.entity.creature;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.entity.creature.WreckerEntity;
import com.wizardingcraft.entity.creature.WreckerEntity.Stance;
import com.wizardingcraft.spell.SpellCatalog;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Boots, coat tails and a wand arm, and the light under the hat that sweeps over whoever it looks at. */
public final class WreckerRenderer extends CreatureRenderer<WreckerEntity> {
    private static final float SIZE = 0.9375F;
    private static final int FALSE_LIGHT = 0xB4EE30;
    private static final float EASE = 0.22F;

    public WreckerRenderer(EntityRendererFactory.Context context) {
        super(context, "wrecker", SIZE, 0.5F);
    }

    @Override
    protected void pose(Mesh mesh, WreckerEntity wrecker, float tickDelta, float time, float headYaw, float headPitch) {
        float stride = wrecker.limbAnimator.getPos(tickDelta) * 0.62F;
        float speed = Math.min(1.0F, wrecker.limbAnimator.getSpeed(tickDelta));
        float breath = sin(time * 0.07F);
        mesh.part("right_leg").turn(cos(stride) * speed, 0.0F, 0.0F);
        mesh.part("left_leg").turn(-cos(stride) * speed, 0.0F, 0.0F);
        mesh.part("body").move(0.0F, 0.12F * breath, 0.0F);
        mesh.part("head").turn(headPitch * 0.8F, headYaw, 0.03F * sin(time * 0.05F));
        mesh.part("flame").scale = 0.94F + 0.07F * sin(time * 0.8F) * sin(time * 0.31F);
        float swing = 0.12F + 0.55F * speed;
        mesh.part("right_tail").turn(-swing + 0.08F * sin(time * 0.17F) - 0.3F * speed * cos(stride), 0.0F, 0.05F);
        mesh.part("left_tail").turn(-swing + 0.08F * sin(time * 0.17F + 1.3F) + 0.3F * speed * cos(stride), 0.0F, -0.05F);

        Stance stance = wrecker.stance();
        float arm = 0.35F + 0.05F * breath - 0.4F * speed * cos(stride);
        float bend = 0.45F;
        float across = 0.0F;
        float other = 0.05F + 0.6F * speed * cos(stride);
        float otherOut = -0.08F;
        int light = 0xFFFFFFFF;
        switch (stance) {
            case CALM -> other += 0.1F * breath;
            case AIMS -> {
                arm = 1.5F + 0.03F * sin(time * 0.9F);
                bend = 0.0F;
                other = -0.35F;
                otherOut = -0.7F;
            }
            case GATHERS -> {
                arm = 1.62F + 0.05F * sin(time * 1.9F);
                bend = 0.0F;
                other = 1.9F + 0.06F * sin(time * 1.7F);
                otherOut = -0.5F;
                light = 0xFF000000 | SpellCatalog.ECLIPSE_LANCE.primaryColor();
                mesh.part("body").turn(0.1F, 0.0F, 0.0F);
            }
            case GUARDS -> {
                arm = 1.25F;
                bend = 0.35F;
                across = 0.45F;
                other = 0.9F;
                otherOut = 0.1F;
            }
        }
        mesh.part("right_arm").turn(arm, across + headYaw * 0.6F, 0.04F);
        mesh.part("right_hand").turn(bend, 0.0F, 0.0F);
        // However the arm is held, the wand points at the other one.
        mesh.part("wand").turn((stance == Stance.GUARDS ? -0.2F : -arm - bend) + headPitch * 0.6F, 0.0F, 0.0F);
        mesh.part("left_arm").turn(other, 0.0F, otherOut);
        mesh.part("left_hand").turn(0.3F, 0.0F, 0.0F);
        mesh.part("flame").tint = light;
    }

    @Override
    protected void adorn(Mesh mesh, WreckerEntity wrecker, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        if (wrecker.isDead()) {
            return;
        }
        Vec3d face = wrecker.getLerpedPos(tickDelta).add(0.0, 1.62, 0.0);
        Vec3d looks = Vec3d.fromPolar(wrecker.getPitch(tickDelta), MathHelper.lerpAngleDegrees(tickDelta, wrecker.prevHeadYaw, wrecker.headYaw));
        int color = wrecker.stance() == Stance.GATHERS ? SpellCatalog.ECLIPSE_LANCE.primaryColor() : FALSE_LIGHT;
        float flicker = 0.9F + 0.1F * sin((wrecker.age + tickDelta) * 0.7F);
        FxStage.sketch(wrecker, canvas -> {
            Vec3d from = face.add(looks.multiply(0.3));
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, from, 0.62 * flicker, 0.0, color, 0.42F);
            canvas.lightCone(from, from.add(looks.multiply(5.0)), 0.16, 1.25, color, 0.13F * flicker);
        });
    }

    /** The hat falls first, and then there is only an empty coat. */
    @Override
    protected void place(MatrixStack matrices, WreckerEntity wrecker, float tickDelta, float time) {
        if (wrecker.deathTime > 0) {
            float gone = Math.min(1.0F, (wrecker.deathTime + tickDelta) / 18.0F);
            matrices.scale(1.0F + gone * EASE, 1.0F - gone * 0.92F, 1.0F + gone * EASE);
        }
    }
}
