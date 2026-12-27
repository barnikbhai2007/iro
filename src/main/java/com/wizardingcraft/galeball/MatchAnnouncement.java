package com.wizardingcraft.galeball;

import com.wizardingcraft.order.MagicOrder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.function.ValueLists;

import java.util.Optional;

/**
 * A banner shown over the scoreboard.
 *
 * @param order  the team it is about, empty when it concerns both
 * @param points points gained, zero when it is not a score
 */
public record MatchAnnouncement(Kind kind, Optional<MagicOrder> order, int points) {
    public static final PacketCodec<ByteBuf, MatchAnnouncement> PACKET_CODEC = PacketCodec.tuple(
            Kind.PACKET_CODEC, MatchAnnouncement::kind,
            PacketCodecs.optional(MagicOrder.PACKET_CODEC), MatchAnnouncement::order,
            PacketCodecs.VAR_INT, MatchAnnouncement::points,
            MatchAnnouncement::new);

    public enum Kind {
        KICKOFF,
        GOAL,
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
