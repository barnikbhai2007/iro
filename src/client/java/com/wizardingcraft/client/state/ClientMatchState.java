package com.wizardingcraft.client.state;

import com.wizardingcraft.galeball.MatchAnnouncement;
import com.wizardingcraft.galeball.MatchPhase;
import com.wizardingcraft.network.payload.MatchHudPayload;
import com.wizardingcraft.order.MagicOrder;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * This client's copy of the Galeball scoreboard. Between packets it runs the clock, plays banners one
 * after another, and beats the Straystar pulse faster the closer the star is.
 */
public final class ClientMatchState {
    private static final int BANNER_TICKS = 60;
    private static final int MAX_QUEUED_BANNERS = 4;
    private static final float SLOWEST_PULSE = 0.05F;
    private static final float FASTEST_PULSE = 0.45F;

    private static final MatchHudPayload NO_MATCH = new MatchHudPayload(
            MatchPhase.IDLE,
            new MatchHudPayload.Side(MagicOrder.KILN, 0),
            new MatchHudPayload.Side(MagicOrder.TIDE, 0),
            0, 0.0F, Optional.empty());

    private static final Deque<MatchAnnouncement> QUEUE = new ArrayDeque<>();

    private static MatchHudPayload match = NO_MATCH;
    private static int ticksRemaining;
    private static @Nullable MatchAnnouncement banner;
    private static int bannerAge;
    private static float pulse;

    private ClientMatchState() {
    }

    public static void accept(MatchHudPayload payload) {
        match = payload;
        ticksRemaining = payload.ticksRemaining();
        payload.announcement().ifPresent(announcement -> {
            if (QUEUE.size() == MAX_QUEUED_BANNERS) {
                QUEUE.removeFirst();
            }
            QUEUE.addLast(announcement);
        });
        if (payload.phase() == MatchPhase.IDLE) {
            QUEUE.clear();
            banner = null;
        }
    }

    public static void tick() {
        if (match.phase().isTimed() && ticksRemaining > 0) {
            ticksRemaining--;
        }

        float proximity = match.straystarProximity();
        pulse = proximity > 0.0F
                ? MathHelper.fractionalPart(pulse + MathHelper.lerp(proximity, SLOWEST_PULSE, FASTEST_PULSE))
                : 0.0F;

        if (banner != null && ++bannerAge >= BANNER_TICKS) {
            banner = null;
        }
        if (banner == null && !QUEUE.isEmpty()) {
            banner = QUEUE.removeFirst();
            bannerAge = 0;
        }
    }

    public static void reset() {
        match = NO_MATCH;
        ticksRemaining = 0;
        QUEUE.clear();
        banner = null;
        pulse = 0.0F;
    }

    public static boolean isActive() {
        return match.phase() != MatchPhase.IDLE;
    }

    public static MatchPhase phase() {
        return match.phase();
    }

    public static MatchHudPayload.Side home() {
        return match.home();
    }

    public static MatchHudPayload.Side away() {
        return match.away();
    }

    /** Whole seconds left in the current phase, rounded up so the clock ends on zero. */
    public static int secondsRemaining() {
        return MathHelper.ceilDiv(ticksRemaining, 20);
    }

    public static float straystarProximity() {
        return match.straystarProximity();
    }

    /** Strength of the current Straystar beat: 1 on the beat, fading to 0 before the next. */
    public static float straystarPulse() {
        return match.straystarProximity() > 0.0F ? 1.0F - pulse : 0.0F;
    }

    public static Optional<MatchAnnouncement> banner() {
        return Optional.ofNullable(banner);
    }

    /** How far through its time on screen the current banner is, from 0 to 1. */
    public static float bannerProgress(float tickDelta) {
        return MathHelper.clamp((bannerAge + tickDelta) / BANNER_TICKS, 0.0F, 1.0F);
    }
}
