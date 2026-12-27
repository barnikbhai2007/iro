package com.wizardingcraft.client.state;

import com.wizardingcraft.galeball.MatchAnnouncement;
import com.wizardingcraft.galeball.MatchPhase;
import com.wizardingcraft.galeball.Position;
import com.wizardingcraft.house.House;
import com.wizardingcraft.network.payload.MatchHudPayload;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * This client's copy of the Galeball scoreboard. Between packets it runs the clock, plays banners one
 * after another, and beats the Straystar pulse faster the closer the star is.
 */
public final class ClientMatchState {
    private static final int BANNER_TICKS = 60;
    /** The last word of a match stays up for longer. */
    private static final int VERDICT_TICKS = 112;
    /** A match that has not been heard of for this long is over, or too far away to matter. */
    private static final int SILENCE = 60;
    /** While another one waits, a banner only stays for as long as it takes to read it. */
    private static final int SHORTEST_TICKS = 28;
    private static final int ROLLS_UP = 7;
    private static final int MAX_QUEUED_BANNERS = 4;
    private static final float SLOWEST_PULSE = 0.05F;
    private static final float FASTEST_PULSE = 0.45F;

    private static final MatchHudPayload NO_MATCH = new MatchHudPayload(
            MatchPhase.IDLE,
            new MatchHudPayload.Side(House.KILN, 0, Optional.empty()),
            new MatchHudPayload.Side(House.TIDE, 0, Optional.empty()),
            0, 0.0F, Optional.empty());

    private static final Deque<MatchAnnouncement> QUEUE = new ArrayDeque<>();

    private static MatchHudPayload match = NO_MATCH;
    private static int ticksRemaining;
    private static @Nullable MatchAnnouncement banner;
    private static int bannerAge;
    /** The age at which it is gone. */
    private static int bannerEnds;
    private static float pulse;
    private static boolean beats;
    private static int silence;

    private ClientMatchState() {
    }

    public static void accept(MatchHudPayload payload) {
        match = payload;
        silence = 0;
        ticksRemaining = payload.ticksRemaining();
        payload.announcement().ifPresent(announcement -> {
            if (announcement.kind() == MatchAnnouncement.Kind.STRAYSTAR_CAUGHT || announcement.kind() == MatchAnnouncement.Kind.LAST_LIGHT) {
                forget(MatchAnnouncement.Kind.STRAYSTAR_SIGHTED);
            }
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

    /** Takes down a banner that is not true any more. */
    private static void forget(MatchAnnouncement.Kind kind) {
        QUEUE.removeIf(waiting -> waiting.kind() == kind);
        if (banner != null && banner.kind() == kind) {
            bannerEnds = Math.min(bannerEnds, bannerAge + ROLLS_UP);
        }
    }

    public static void tick() {
        if (isActive() && ++silence > SILENCE) {
            accept(new MatchHudPayload(MatchPhase.IDLE, match.home(), match.away(), 0, 0.0F, Optional.empty()));
        }
        if (match.phase().isTimed() && ticksRemaining > 0) {
            ticksRemaining--;
        }

        float proximity = match.straystarProximity();
        float next = proximity > 0.0F ? pulse + MathHelper.lerp(proximity, SLOWEST_PULSE, FASTEST_PULSE) : 0.0F;
        beats = next >= 1.0F;
        pulse = MathHelper.fractionalPart(next);

        if (banner != null) {
            if (!QUEUE.isEmpty()) {
                // The next one is waiting already.
                bannerEnds = Math.min(bannerEnds, Math.max(bannerAge, SHORTEST_TICKS) + ROLLS_UP);
            }
            if (++bannerAge >= bannerEnds) {
                banner = null;
            }
        }
        if (banner == null && !QUEUE.isEmpty()) {
            banner = QUEUE.removeFirst();
            bannerAge = 0;
            bannerEnds = isVerdict(banner) ? VERDICT_TICKS : BANNER_TICKS;
        }
    }

    public static void reset() {
        match = NO_MATCH;
        ticksRemaining = 0;
        QUEUE.clear();
        banner = null;
        pulse = 0.0F;
        beats = false;
        silence = 0;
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

    /** The House that this player plays for. Empty for those who only watch. */
    public static Optional<House> ownHouse() {
        return !isActive() ? Optional.empty() : Stream.of(match.home(), match.away()).filter(MatchHudPayload.Side::isYours).map(MatchHudPayload.Side::house).findFirst();
    }

    /** Whole seconds left in the current phase, rounded up so the clock ends on zero. */
    public static int secondsRemaining() {
        return MathHelper.ceilDiv(ticksRemaining, 20);
    }

    /** What this player does in their team, if they play. */
    public static Optional<Position> place() {
        return home().place().or(() -> away().place());
    }

    /** Ticks since the clock last went on by a second. */
    public static float sinceSecond(float tickDelta) {
        return Math.floorMod(-ticksRemaining, 20) + tickDelta;
    }

    public static float straystarProximity() {
        return match.straystarProximity();
    }

    /** Whether a beat of the Straystar falls on this tick. */
    public static boolean isOnBeat() {
        return beats;
    }

    /** Strength of the current Straystar beat: 1 on the beat, fading to 0 before the next. */
    public static float straystarPulse() {
        return match.straystarProximity() > 0.0F ? 1.0F - pulse : 0.0F;
    }

    public static Optional<MatchAnnouncement> banner() {
        return Optional.ofNullable(banner);
    }

    /** Ticks since the current banner came up. */
    public static float bannerAge(float tickDelta) {
        return bannerAge + tickDelta;
    }

    /** The age at which the current banner is gone, in ticks. */
    public static int bannerEnds() {
        return bannerEnds;
    }

    public static boolean isVerdict(MatchAnnouncement announcement) {
        return announcement.kind() == MatchAnnouncement.Kind.VICTORY || announcement.kind() == MatchAnnouncement.Kind.DRAW;
    }
}
