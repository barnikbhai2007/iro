package com.wizardingcraft.spell;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.function.ValueLists;

/** Visual building blocks. A spell is drawn by combining a few of these. */
public enum VfxType {
    /** A spiralling streak from origin to target. */
    BEAM,
    /** A glare and a spray of sparks from the origin. */
    BURST,
    /** A flat ring racing outward. Intensity is the final radius in blocks. */
    SHOCKWAVE,
    /** A turning compass rose that faces the target. Intensity is the radius in blocks. */
    RUNE_RING,
    /** Two strands winding upward around the origin. Intensity is the radius in blocks. */
    HELIX,
    /** The tether between two clashing bolts, with a knot placed by {@code balance}. */
    CLASH,
    /** Camera shake that fades with distance from the origin. Intensity runs from 0 to 1. */
    SHAKE,
    /** A coloured glow around the edge of the screen. Intensity runs from 0 to 1. */
    FLASH,
    /** A light source that fades out. Intensity runs from 0 to 1. */
    LIGHT;

    public static final PacketCodec<ByteBuf, VfxType> PACKET_CODEC = PacketCodecs.indexed(
            ValueLists.createIdToValueFunction(VfxType::ordinal, values(), ValueLists.OutOfBoundsHandling.ZERO),
            VfxType::ordinal);
}
