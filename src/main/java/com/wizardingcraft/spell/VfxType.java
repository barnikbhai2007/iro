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
    LIGHT,
    /** Magic leaving a wand: a star at its tip that opens towards the target. */
    CAST,
    /** Magic failing to leave a wand: a small grey puff and a few dead sparks. */
    FIZZLE,
    /** A bell of light that rings once and sends its rings outward. Intensity is its size. */
    TOLL,
    /** Stars going round and round above the origin. */
    STARS,
    /** A braid of light between a wand and what it has lifted, which hangs in a slow swirl. */
    TETHER,
    /** A pane of faceted sea-glass two blocks ahead of the entity the origin is pinned to. */
    PANE,
    /** A thrown arc of water. Intensity is how far the arc's middle rises above a straight line. */
    WATER_JET,
    /** Brass rings that turn against each other in front of a lock until it gives. */
    UNLATCH,
    /** Bands of grey runes closing around the origin. Intensity is their radius. */
    BANDS,
    /** The flame that hangs off a wand tip. */
    WICK,
    /** A handful of bright sparks thrown from the origin towards the target. Intensity is how many. */
    SPARKS,
    /** Glowing mist drawn in towards a wand tip. Intensity runs from 0 to 1 as the spell gathers. */
    MIST,
    /** A person made of fog that stands at the origin and faces the target. */
    SILHOUETTE,
    /** Fog that folds in at the origin and opens again at the target. */
    FOG,
    /** A golden thread that arcs from the origin to the target. Intensity is how far its middle rises. */
    ARC,
    /** A blast of wind from the origin towards the target. Intensity is how many blocks it reaches. */
    GUST,
    /** Clear ice around the origin, as high as the target. Intensity is its radius. */
    ICE,
    /** Frost that creeps outward over the ground. Intensity is the radius in blocks. */
    FROST,
    /** Hearts that float up from around the origin. Intensity is how many. */
    HEARTS,
    /** Paper and streamers thrown from the origin towards the target. Intensity is how many blocks they reach. */
    CONFETTI,
    /** A pointed paper hat on the head of whoever the origin is pinned to. */
    PARTY_HAT,
    /** Drops that fall from the origin. Intensity is how many. */
    DRIPS,
    /** A black sun with a ring of white gold around it. Intensity is its radius in blocks. */
    ECLIPSE,
    /** A rocket that climbs from the origin and bursts at the target when its time is up. Intensity is how wide it opens. */
    FIREWORK,
    /** The same, but its sparks draw the animal of the House with the origin's first colour. Intensity is half its height in blocks. */
    EMBLEM,
    /** Rings that spread in the plane of a gate after a goal. The target is a point behind it, intensity the size of the gate. */
    RIPPLE,
    /** Darkness that closes in from the edge of the screen. Intensity runs from 0 to 1. */
    DIM,
    /** A golden shimmer around whoever the origin is pinned to. Intensity is how tall they are. */
    AURA,
    /** Letters that drift up from a sleeper. */
    SLUMBER,
    /** Steam that spills over the ground and hangs there for a while. Intensity is the radius in blocks. */
    BREW_CLOUD,
    /** Rings of a clock that turns back around the origin. Intensity is their radius in blocks. */
    EBB,
    /** A knotted net over whoever the origin is pinned to. Intensity is its radius in blocks. */
    NET;

    public static final PacketCodec<ByteBuf, VfxType> PACKET_CODEC = PacketCodecs.indexed(
            ValueLists.createIdToValueFunction(VfxType::ordinal, values(), ValueLists.OutOfBoundsHandling.ZERO),
            VfxType::ordinal);
}
