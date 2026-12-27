package com.wizardingcraft.spell;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.function.ValueLists;

/** Visual building blocks. A spell is drawn by combining a few of these. */
public enum VfxType {
    /** A bolt of energy that races from origin to target. */
    BEAM,
    /** A star of light in the spell's colours that opens at the origin. Intensity is its size. */
    BURST,
    /** Fire, smoke, flying earth and scorched ground, with its own light and camera shake. Intensity is the radius in blocks. */
    EXPLOSION,
    /** A flat ring racing outward. Intensity is the final radius in blocks. */
    SHOCKWAVE,
    /** A magic circle that writes itself into the air, facing the target. Intensity is the radius in blocks. */
    RUNE_CIRCLE,
    /** Ribbons of light winding up around the origin. Intensity is the radius in blocks. */
    HELIX,
    /** The tether between two clashing bolts, with a knot placed by {@code balance}. */
    CLASH,
    /** A fan of flame from the origin towards the target. Intensity is how many blocks it reaches. */
    FLAME_FAN,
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
