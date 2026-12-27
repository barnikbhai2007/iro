package com.wizardingcraft.client.vfx;

import com.wizardingcraft.client.state.ClientMatchState;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.galeball.MatchPhase;

import java.util.function.LongSupplier;

/**
 * Brings the sun down for the Last Light of a Galeball match, only for those who see it. The world itself keeps its
 * time: this client just looks at another hour, and so do its sky, its shadows and any shader pack.
 */
public final class LastLightSky {
    private static final int DAY = 24000;
    /** The sun has just gone, and the first stars are out. */
    private static final int DUSK = 13200;
    /** Between these it is dark enough already. */
    private static final int NIGHTFALL = 12800;
    private static final int DAYBREAK = 23200;
    private static final float SETS_IN = 70.0F;
    private static final float RISES_IN = 50.0F;

    private static float progress;
    private static boolean isOff;

    private LastLightSky() {
    }

    public static void tick() {
        MatchPhase phase = ClientMatchState.phase();
        boolean isDusk = phase == MatchPhase.LAST_LIGHT || phase == MatchPhase.FINISHED;
        progress = Ease.clamp(progress + (isDusk ? 1.0F / SETS_IN : -1.0F / RISES_IN));
    }

    /** How far the sun has come down, from 0 to 1. */
    public static float share() {
        return progress * progress * (3.0F - 2.0F * progress);
    }

    /** How many ticks later than it is this client takes it to be. */
    public static long shift(long timeOfDay) {
        long hour = Math.floorMod(timeOfDay, DAY);
        if (isOff || progress <= 0.0F || hour >= NIGHTFALL && hour <= DAYBREAK) {
            return 0L;
        }
        return (long) (share() * Math.floorMod(DUSK - hour, DAY));
    }

    /** Asks for the time as it really is. */
    public static long withoutShift(LongSupplier question) {
        isOff = true;
        try {
            return question.getAsLong();
        } finally {
            isOff = false;
        }
    }

    public static void reset() {
        progress = 0.0F;
    }
}
