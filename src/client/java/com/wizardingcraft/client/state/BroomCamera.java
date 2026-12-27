package com.wizardingcraft.client.state;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.client.input.BroomControls;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

/** What flying does to the view. It leans into turns, opens up with speed, and stands back to show the broom. */
public final class BroomCamera {
    /** How much of the broom's lean the view follows. */
    private static final float LEAN = 0.42F;
    private static final float WIDER_AT_SPEED = 0.07F;
    private static final float WIDER_WITH_BOOST = 0.15F;
    private static final float BACK = 0.3F;
    private static final float BACK_AT_SPEED = 0.25F;
    private static final float EASE = 0.16F;

    private static float roll;
    private static float previousRoll;
    private static float width = 1.0F;
    private static float previousWidth = 1.0F;
    private static float distance = 1.0F;
    private static float previousDistance = 1.0F;

    private BroomCamera() {
    }

    public static void tick(MinecraftClient client) {
        previousRoll = roll;
        previousWidth = width;
        previousDistance = distance;
        BroomEntity broom = BroomControls.broomOf(client);
        float wantedRoll = 0.0F;
        float wantedWidth = 1.0F;
        float wantedDistance = 1.0F;
        if (broom != null) {
            float rush = Math.min(1.0F, broom.rush(1.0F));
            wantedRoll = broom.roll(1.0F) * LEAN;
            wantedWidth += WIDER_AT_SPEED * rush + (broom.isBoosting() ? WIDER_WITH_BOOST * rush : 0.0F);
            wantedDistance += BACK + BACK_AT_SPEED * rush;
        }
        roll += (wantedRoll - roll) * 0.5F;
        width += (wantedWidth - width) * EASE;
        distance += (wantedDistance - distance) * EASE;
    }

    /** Degrees to turn the picture by. Follows the game's own setting for such effects. */
    public static float roll(float tickDelta) {
        return MathHelper.lerp(tickDelta, previousRoll, roll) * strength();
    }

    /** What to multiply the field of view by. */
    public static float width(float tickDelta) {
        return 1.0F + (MathHelper.lerp(tickDelta, previousWidth, width) - 1.0F) * strength();
    }

    /** What to multiply the distance of the third-person view by. */
    public static float distance(float tickDelta) {
        return MathHelper.lerp(tickDelta, previousDistance, distance);
    }

    private static float strength() {
        return MinecraftClient.getInstance().options.getFovEffectScale().getValue().floatValue();
    }

    public static void reset() {
        roll = 0.0F;
        previousRoll = 0.0F;
        width = 1.0F;
        previousWidth = 1.0F;
        distance = 1.0F;
        previousDistance = 1.0F;
    }
}
