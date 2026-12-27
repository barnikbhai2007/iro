package com.wizardingcraft.client.render.entity.creature;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.entity.creature.NetcasterEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** Eight legs that take turns, and two lights that blink before the net comes. */
public final class NetcasterRenderer extends CreatureRenderer<NetcasterEntity> {
    private static final int LEGS = 4;
    private static final int LURE = 0x2FD8C8;
    private static final float QUARTERS = MathHelper.HALF_PI;
    private static final float[] FAN = {0.62F, 0.2F, -0.22F, -0.66F};

    public NetcasterRenderer(EntityRendererFactory.Context context) {
        super(context, "netcaster", 1.0F, 1.0F);
    }

    @Override
    protected void pose(Mesh mesh, NetcasterEntity crab, float tickDelta, float time, float headYaw, float headPitch) {
        float stride = crab.limbAnimator.getPos(tickDelta) * 1.1F;
        float speed = Math.min(1.0F, crab.limbAnimator.getSpeed(tickDelta) * 1.3F);
        float throwing = crab.throwing(tickDelta);
        float rears = throwing < 0.0F ? 0.0F : throwing < NetcasterEntity.WINDUP_TICKS ? MathHelper.clamp(throwing / 8.0F, 0.0F, 1.0F)
                : MathHelper.clamp(1.0F - (throwing - NetcasterEntity.WINDUP_TICKS) / 3.0F, -0.5F, 1.0F);
        float breath = sin(time * 0.1F);
        mesh.part("body").move(0.0F, 0.35F * breath + 1.6F * rears, 1.5F * rears);
        mesh.part("body").turn(0.36F * rears, headYaw * 0.25F, 0.04F * sin(stride * 2.0F) * speed);
        mesh.part("mouth").move(0.0F, 0.25F * sin(time * 0.5F), 0.0F);

        for (int side = 1; side >= -1; side -= 2) {
            String name = side > 0 ? "right" : "left";
            for (int k = 0; k < LEGS; k++) {
                float phase = stride + k * QUARTERS + (side > 0 ? 0.0F : MathHelper.PI);
                float swing = cos(phase) * 0.42F * speed;
                float lift = Math.max(0.0F, sin(phase)) * 0.45F * speed + 0.03F * sin(time * 0.1F + k);
                mesh.part(name + "_leg" + k).turn(0.0F, (FAN[k] + swing) * side, (lift - 0.36F * rears * (k < 2 ? 0.7F : 1.3F)) * side);
                mesh.part(name + "_shin" + k).turn(0.0F, 0.0F, lift * -0.7F * side);
            }
            float bob = sin(time * 0.13F + side) * 0.12F;
            mesh.part(name + "_lure").turn(bob - 0.25F * rears, 0.2F * bob * side, 0.1F * side);
            mesh.part(name + "_bulb").turn(-bob * 1.4F + 0.3F * rears, 0.0F, 0.12F * sin(time * 0.17F + side * 2.0F));
            mesh.part(name + "_bulb").scale = 1.0F + 0.25F * blink(throwing);

            float bite = crab.getHandSwingProgress(tickDelta);
            float snap = bite > 0.0F ? sin(bite * MathHelper.PI) : 0.0F;
            mesh.part(name + "_claw").turn(0.12F * breath + 0.7F * Math.max(0.0F, rears) + 0.5F * snap, (0.1F + 0.35F * snap) * side, 0.0F);
            mesh.part(name + "_thumb").turn(0.0F, -(0.16F + 0.1F * sin(time * 0.21F + side) + 0.5F * snap) * side, 0.0F);
        }
    }

    /** Its lights go on and off quickly while it winds up. */
    private static float blink(float throwing) {
        return throwing < 0.0F || throwing > NetcasterEntity.WINDUP_TICKS ? 0.0F : 0.5F + 0.5F * sin(throwing * 1.6F);
    }

    /** It ends up on its back. */
    @Override
    protected void place(MatrixStack matrices, NetcasterEntity crab, float tickDelta, float time) {
        if (crab.deathTime > 0) {
            float over = MathHelper.sqrt(Math.min(1.0F, (crab.deathTime + tickDelta - 1.0F) / 12.0F));
            matrices.translate(0.0F, 0.9F * over, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(over * 180.0F));
        }
    }

    @Override
    protected void adorn(Mesh mesh, NetcasterEntity crab, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        if (crab.isDead()) {
            return;
        }
        float shine = 0.34F + 0.5F * blink(crab.throwing(tickDelta));
        float turn = MathHelper.lerpAngleDegrees(tickDelta, crab.prevBodyYaw, crab.bodyYaw) * DEGREE;
        Vec3d ahead = new Vec3d(-sin(turn), 0.0, cos(turn));
        Vec3d right = new Vec3d(-ahead.z, 0.0, ahead.x);
        Vec3d middle = crab.getLerpedPos(tickDelta).add(ahead.multiply(0.98)).add(0.0, 1.16, 0.0);
        FxStage.sketch(crab, canvas -> {
            for (int side = 1; side >= -1; side -= 2) {
                canvas.sprite(FxTexture.GLOW, Blend.GLOW, middle.add(right.multiply(0.33 * side)), 0.42, 0.0, LURE, shine);
            }
        });
    }
}
