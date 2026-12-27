package com.wizardingcraft.client.vfx.sky;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;

/** The server moves the time once a tick. While it hurries, this fills in the frames in between, so that sun and shadows glide. */
public final class SkyGlide {
    /** Up to here it glides. Anything faster is somebody setting the time. */
    private static final long FASTEST = 400;

    private static long before;
    private static long now;

    private SkyGlide() {
    }

    public static void tick(ClientWorld world) {
        before = now;
        now = world.getLunarTime();
    }

    public static void reset() {
        before = 0;
        now = 0;
    }

    /** @param time what the clock says. @return what the sky shows */
    public static long timeShown(long time, float tickDelta) {
        long step = Math.abs(now - before);
        return step < 2 || step > FASTEST ? time : MathHelper.lfloor(MathHelper.lerp(tickDelta, (double) before, (double) now));
    }
}
