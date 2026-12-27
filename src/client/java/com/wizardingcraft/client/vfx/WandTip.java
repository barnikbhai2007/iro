package com.wizardingcraft.client.vfx;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Finds the tip of a held wand as it appears on this screen, so that magic comes out of it exactly. */
public final class WandTip {
    /** In first person: blocks to the side, below and ahead of the eye, as the held item is drawn. */
    private static final double SIDE = 0.36;
    private static final double BELOW = 0.27;
    private static final double AHEAD = 1.15;
    /** Held items are always drawn with a 70 degree field of view, whatever the world uses. */
    private static final double HAND_VIEW_SCALE = 1.0 / Math.tan(Math.toRadians(35.0));

    /** On other players: where a raised arm starts, and how far the wand reaches from there. */
    private static final double SHOULDER_HEIGHT = 0.74;
    private static final double SHOULDER_SIDE = 0.34;
    private static final double REACH = 1.25;

    private static double worldViewScale = HAND_VIEW_SCALE;

    private WandTip() {
    }

    /** @param scale the vertical scale of the world's projection matrix this frame */
    public static void setWorldViewScale(float scale) {
        worldViewScale = scale;
    }

    public static Vec3d of(Entity holder, float tickDelta) {
        double side = holder instanceof LivingEntity living && living.getMainArm() == Arm.LEFT ? -1.0 : 1.0;
        Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        if (holder == camera.getFocusedEntity() && !camera.isThirdPerson()) {
            // The world is seen through a wider or narrower lens than the hand, so the offsets are
            // stretched until both land on the same spot of the screen.
            double stretch = HAND_VIEW_SCALE / worldViewScale;
            Vec3d right = new Vec3d(camera.getDiagonalPlane()).multiply(-side * SIDE * stretch);
            Vec3d down = new Vec3d(camera.getVerticalPlane()).multiply(-BELOW * stretch);
            Vec3d ahead = new Vec3d(camera.getHorizontalPlane()).multiply(AHEAD);
            return camera.getPos().add(right).add(down).add(ahead);
        }
        float bodyYaw = holder instanceof LivingEntity living
                ? MathHelper.lerpAngleDegrees(tickDelta, living.prevBodyYaw, living.bodyYaw)
                : holder.getYaw(tickDelta);
        double turn = Math.toRadians(bodyYaw);
        Vec3d shoulder = holder.getLerpedPos(tickDelta).add(
                -Math.cos(turn) * SHOULDER_SIDE * side, holder.getHeight() * SHOULDER_HEIGHT, -Math.sin(turn) * SHOULDER_SIDE * side);
        return shoulder.add(holder.getRotationVec(tickDelta).multiply(REACH));
    }
}
