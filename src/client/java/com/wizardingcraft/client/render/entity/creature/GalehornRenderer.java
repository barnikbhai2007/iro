package com.wizardingcraft.client.render.entity.creature;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.entity.creature.GalehornEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Trots, gallops, bows and spreads its wings, which lie folded along its sides otherwise. */
public final class GalehornRenderer extends CreatureRenderer<GalehornEntity> {
    private static final float QUARTER = MathHelper.HALF_PI;

    public GalehornRenderer(EntityRendererFactory.Context context) {
        super(context, "galehorn", 1.0F, 0.75F);
    }

    @Override
    protected void pose(Mesh mesh, GalehornEntity galehorn, float tickDelta, float time, float headYaw, float headPitch) {
        float spread = galehorn.spread(tickDelta);
        float bow = galehorn.bow(tickDelta);
        float speed = Math.min(1.0F, galehorn.limbAnimator.getSpeed(tickDelta)) * (1.0F - spread);
        float stride = galehorn.limbAnimator.getPos(tickDelta) * 0.55F;
        float gallop = MathHelper.clamp((speed - 0.55F) * 3.0F, 0.0F, 1.0F);
        float breath = sin(time * 0.08F);

        // At a walk its legs take turns. At a gallop both front legs reach out together.
        leg(mesh, "front_right", stride, 0.0F, speed, spread);
        leg(mesh, "front_left", stride, MathHelper.lerp(gallop, MathHelper.PI, 0.5F), speed, spread);
        leg(mesh, "back_right", stride, MathHelper.lerp(gallop, MathHelper.PI, MathHelper.PI - 0.3F), speed, -spread);
        leg(mesh, "back_left", stride, MathHelper.lerp(gallop, 0.0F, MathHelper.PI + 0.3F), speed, -spread);

        float climbs = MathHelper.clamp((float) (galehorn.getY() - galehorn.prevY), -0.6F, 0.6F);
        mesh.part("body").turn(gallop * 0.09F * sin(stride * 1.0F) + spread * climbs * 0.55F - 0.24F * bow, 0.0F, 0.0F);
        mesh.part("body").move(0.0F, gallop * 1.2F * Math.abs(cos(stride)) - 2.2F * bow + 0.1F * breath, 0.0F);
        if (bow > 0.0F) {
            mesh.part("front_right_leg").turn(0.95F * bow, 0.0F, 0.0F);
            mesh.part("front_right_shin").turn(-1.7F * bow, 0.0F, 0.0F);
            mesh.part("front_left_leg").turn(0.5F * bow, 0.0F, 0.0F);
        }
        mesh.part("neck").turn(-0.12F - 0.95F * bow - 0.3F * spread - 0.15F * gallop + 0.02F * breath, headYaw * 0.4F, 0.0F);
        mesh.part("head").turn(MathHelper.clamp(headPitch, -0.6F, 0.5F) + 0.2F * spread - 0.25F * bow, headYaw * 0.5F, 0.0F);
        mesh.part("tail").turn(0.3F * speed + 0.3F * spread, 0.0F, 0.18F * sin(time * 0.25F) * (0.4F + speed));

        boolean trusts = galehorn.isTamed() && !galehorn.isBaby();
        mesh.part("saddle").visible = trusts;
        mesh.part("bridle").visible = trusts;
        wings(mesh, galehorn, tickDelta, time, spread);
    }

    private static void leg(Mesh mesh, String name, float stride, float phase, float speed, float tuck) {
        float swing = cos(stride + phase);
        mesh.part(name + "_leg").turn(swing * 0.85F * speed + tuck * 0.75F, 0.0F, 0.0F);
        mesh.part(name + "_shin").turn(-Math.max(0.0F, sin(stride + phase)) * 1.1F * speed - Math.abs(tuck) * 1.1F, 0.0F, 0.0F);
    }

    /** From flat against its flanks to wide open. */
    private static void wings(Mesh mesh, GalehornEntity galehorn, float tickDelta, float time, float spread) {
        float beat = galehorn.wingbeat(tickDelta);
        float open = Math.max(spread, beat < 1.0F ? sin(beat * MathHelper.PI) * 0.8F : 0.0F);
        // Somebody's legs are in the way of wings that are folded tightly.
        float half = galehorn.hasPassengers() ? 0.16F : 0.0F;
        float folded = 1.0F - Math.max(open, half);
        float flap = beat < 1.0F ? 0.95F * sin(beat * MathHelper.TAU) : 0.0F;
        float sway = spread * (0.06F * sin(time * 0.14F) + 0.12F);
        for (int side = 1; side >= -1; side -= 2) {
            String name = side > 0 ? "right" : "left";
            mesh.part(name + "_wing").turn(-QUARTER * folded, -QUARTER * 0.94F * folded * side, (flap + sway) * side);
            mesh.part(name + "_wing").move(-0.6F * folded * side, -7.5F * folded, 1.5F * folded);
            mesh.part(name + "_fore").turn(0.0F, 2.75F * folded * side, (flap * 0.55F + sway * 0.7F - 0.1F * spread) * side);
            mesh.part(name + "_fore").move(0.0F, 0.9F * folded, 0.0F);
            mesh.part(name + "_pinion").turn(0.0F, -2.6F * folded * side, (flap * 0.5F + sway * 0.7F) * side);
            mesh.part(name + "_pinion").move(0.0F, 0.9F * folded, 0.0F);
        }
    }

    /** Leans into its turns while it glides. */
    @Override
    protected void place(MatrixStack matrices, GalehornEntity galehorn, float tickDelta, float time) {
        super.place(matrices, galehorn, tickDelta, time);
        float lean = MathHelper.clamp(MathHelper.wrapDegrees(galehorn.getYaw() - galehorn.prevYaw) * 3.0F, -30.0F, 30.0F) * galehorn.spread(tickDelta);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-lean));
    }
}
