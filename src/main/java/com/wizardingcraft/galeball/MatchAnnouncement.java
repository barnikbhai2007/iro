package com.wizardingcraft.galeball;

import com.wizardingcraft.house.House;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.function.ValueLists;

import java.util.Optional;

/**
 * A banner shown over the scoreboard.
 *
 * @param house  the team it is about, empty when it concerns both
 * @param points points gained, zero when it is not a score
 * @param by     the name of whoever did it, blank when it was nobody in particular
 */
public record MatchAnnouncement(Kind kind, Optional<House> house, int points, String by) {
    public static final PacketCodec<ByteBuf, MatchAnnouncement> PACKET_CODEC = PacketCodec.tuple(
            Kind.PACKET_CODEC, MatchAnnouncement::kind,
            PacketCodecs.optional(House.PACKET_CODEC), MatchAnnouncement::house,
            PacketCodecs.VAR_INT, MatchAnnouncement::points,
            PacketCodecs.STRING, MatchAnnouncement::by,
            MatchAnnouncement::new);

    static MatchAnnouncement of(Kind kind) {
        return new MatchAnnouncement(kind, Optional.empty(), 0, "");
    }

    static MatchAnnouncement of(Kind kind, House house, int points, String by) {
        return new MatchAnnouncement(kind, Optional.of(house), points, by);
    }

    public enum Kind {
        KICKOFF,
        GOAL,
        OWN_GOAL,
        STRAYSTAR_SIGHTED,
        STRAYSTAR_CAUGHT,
        LAST_LIGHT,
        VICTORY,
        DRAW;

        public static final PacketCodec<ByteBuf, Kind> PACKET_CODEC = PacketCodecs.indexed(
                ValueLists.createIdToValueFunction(Kind::ordinal, values(), ValueLists.OutOfBoundsHandling.ZERO),
                Kind::ordinal);
    }
}
