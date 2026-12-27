package com.wizardingcraft.client.vfx;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Shakes the camera for heavy impacts. The camera mixins read the offsets every frame.
 *
 * <p>Strength follows the "Distortion Effects" accessibility slider, so players who turn that down
 * get less shake, or none.
 */
public final class CameraShake {
    private static final double FULL_STRENGTH_RANGE = 6.0;
    private static final double SILENT_RANGE = 48.0;
    private static final float MAX_YAW = 2.4F;
    private static final float MAX_PITCH = 1.9F;
    private static final float MAX_ROLL = 2.8F;

    private static float strength;
    private static float previousStrength;
    private static float decayPerTick;
    private static int age;

    private CameraShake() {
    }

    /** @param amount 0 to 1, before distance is taken into account */
    public static void start(Vec3d source, float amount, int durationTicks) {
        Vec3d camera = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
        double distance = camera.distanceTo(source);
        float reach = (float) MathHelper.clampedMap(distance, FULL_STRENGTH_RANGE, SILENT_RANGE, 1.0, 0.0);
        float added = MathHelper.clamp(amount, 0.0F, 1.0F) * reach;
        if (added <= 0.0F) {
            return;
        }
        strength = Math.min(1.0F, strength + added);
        decayPerTick = strength / durationTicks;
    }

    public static void tick() {
        previousStrength = strength;
        strength = Math.max(0.0F, strength - decayPerTick);
        age++;
    }

    public static void reset() {
        strength = 0.0F;
        previousStrength = 0.0F;
        decayPerTick = 0.0F;
    }

    public static boolean isActive() {
        return strength > 0.0F || previousStrength > 0.0F;
    }

    public static float yaw(float tickDelta) {
        return MAX_YAW * offset(tickDelta, 1.9F, 3.1F);
    }

    public static float pitch(float tickDelta) {
        return MAX_PITCH * offset(tickDelta, 2.3F, 3.7F);
    }

    public static float roll(float tickDelta) {
        return MAX_ROLL * offset(tickDelta, 1.6F, 2.7F);
    }

    /** Two sine waves that never line up read as random, but stay smooth at any frame rate. */
    private static float offset(float tickDelta, float slow, float fast) {
        float current = MathHelper.lerp(tickDelta, previousStrength, strength);
        float comfort = MinecraftClient.getInstance().options.getDistortionEffectScale().getValue().floatValue();
        float time = age + tickDelta;
        return current * current * comfort * (0.6F * MathHelper.sin(time * slow) + 0.4F * MathHelper.sin(time * fast + 1.3F));
    }
}
