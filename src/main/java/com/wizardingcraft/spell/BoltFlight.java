package com.wizardingcraft.spell;

/**
 * How a bolt flies. The server tells clients about a bolt only once and both then move it by
 * themselves, so this may depend on nothing but the spell.
 *
 * @param gravity  how much faster it falls each tick, in blocks per tick
 * @param lifetime ticks until it comes to nothing
 * @param width    how far to each side of its path it still catches somebody
 */
public record BoltFlight(double gravity, int lifetime, float width) {
    public static final BoltFlight STRAIGHT = new BoltFlight(0.0, 24, 0.3F);
}
