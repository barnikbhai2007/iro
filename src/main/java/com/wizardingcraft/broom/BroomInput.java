package com.wizardingcraft.broom;

import net.minecraft.util.math.MathHelper;

/**
 * One tick of pilot input.
 *
 * @param pitch    degrees, positive is nose down
 * @param yaw      degrees, wrapped to -180..180
 * @param throttle -1 brakes, 0 coasts, 1 accelerates
 * @param ascend   whether the hover lift is held
 * @param boost    whether the dive boost is held
 */
public record BroomInput(float pitch, float yaw, float throttle, boolean ascend, boolean boost) {
    public static final BroomInput NONE = new BroomInput(0.0F, 0.0F, 0.0F, false, false);

    /** Values arrive from the client, so out-of-range numbers are pulled back into range here. */
    public BroomInput {
        pitch = Float.isFinite(pitch) ? MathHelper.clamp(pitch, -90.0F, 90.0F) : 0.0F;
        yaw = Float.isFinite(yaw) ? MathHelper.wrapDegrees(yaw) : 0.0F;
        throttle = Float.isFinite(throttle) ? MathHelper.clamp(throttle, -1.0F, 1.0F) : 0.0F;
    }
}
