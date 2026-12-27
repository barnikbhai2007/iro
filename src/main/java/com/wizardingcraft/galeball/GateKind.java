package com.wizardingcraft.galeball;

import net.minecraft.util.StringIdentifiable;

/** The three goal gates on each mast. They get smaller and worth more as they climb. */
public enum GateKind implements StringIdentifiable {
    LOW("low_gate", 2.5, 5),
    MIDDLE("middle_gate", 2.0, 10),
    CROWN("crown_gate", 1.5, 20);

    /** How thick the ring is, in blocks. The model in tools/assetgen/fixtures.py uses the same number. */
    public static final double RING = 6.0 / 16;

    private final String id;
    private final double radius;
    private final int points;

    GateKind(String id, double radius, int points) {
        this.id = id;
        this.radius = radius;
        this.points = points;
    }

    @Override
    public String asString() {
        return id;
    }

    /** From the middle of the opening to a flat side, in blocks. */
    public double radius() {
        return radius;
    }

    public int points() {
        return points;
    }

    /** How far the middle of the opening is above the block the gate stands on. */
    public double centerHeight() {
        return radius + RING;
    }

    /** Blocks from the foot of this gate to the foot of the mast piece on top of it. */
    public int height() {
        return (int) Math.round(2 * (radius + RING));
    }
}
