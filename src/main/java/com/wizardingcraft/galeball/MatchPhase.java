package com.wizardingcraft.galeball;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.function.ValueLists;

/** The stages of a Galeball match, in order. */
public enum MatchPhase {
    /** No match. The scoreboard is hidden. */
    IDLE,
    COUNTDOWN,
    PLAYING,
    /** The final 30 seconds after the Straystar is caught or time runs out. Goals count double. */
    LAST_LIGHT,
    FINISHED;

    public static final PacketCodec<ByteBuf, MatchPhase> PACKET_CODEC = PacketCodecs.indexed(
            ValueLists.createIdToValueFunction(MatchPhase::ordinal, values(), ValueLists.OutOfBoundsHandling.ZERO),
            MatchPhase::ordinal);

    /** Whether the match clock is running. */
    public boolean isTimed() {
        return this == COUNTDOWN || this == PLAYING || this == LAST_LIGHT;
    }
}
