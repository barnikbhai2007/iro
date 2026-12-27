package com.wizardingcraft.client.render;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Finds the spot on the screen where a place in the world is. Good for the frame that has just been drawn. */
public final class ScreenSpace {
    /**
     * A spot on the screen: -1 to 1 from left to right and from bottom to top, and beyond that outside of it.
     *
     * @param isAhead false if it is behind the camera. Then only the direction from the middle means something
     */
    public record Spot(double x, double y, boolean isAhead) {
        public boolean isVisible(double margin) {
            return isAhead && Math.abs(x) < 1.0 - margin && Math.abs(y) < 1.0 - margin;
        }
    }

    private static final double NEAREST = 0.05;

    private static final Quaternionf VIEW = new Quaternionf();
    private static Vec3d eye = Vec3d.ZERO;
    private static double scaleX = 1.0;
    private static double scaleY = 1.0;

    private ScreenSpace() {
    }

    public static void capture(WorldRenderContext context) {
        eye = context.camera().getPos();
        context.camera().getRotation().conjugate(VIEW);
        scaleX = context.projectionMatrix().m00();
        scaleY = context.projectionMatrix().m11();
    }

    public static Vec3d eye() {
        return eye;
    }

    public static Spot find(Vec3d place) {
        // The camera looks along its own negative z axis.
        Vector3f seen = VIEW.transform(place.subtract(eye).toVector3f());
        double depth = Math.max(NEAREST, Math.abs(seen.z));
        return new Spot(seen.x / depth * scaleX, seen.y / depth * scaleY, seen.z < 0.0F);
    }
}
