package com.wizardingcraft.broom;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.MathHelper;

/** The three brooms, from the slowest to the fastest. */
public enum BroomKind implements StringIdentifiable {
    SANDPIPER("sandpiper", 16.0, 0.8, 0.17F, 1.3),
    STORMPETREL("stormpetrel", 23.0, 1.1, 0.26F, 1.45),
    PEREGRINE("peregrine", 31.0, 1.5, 0.38F, 1.6);

    public static final Codec<BroomKind> CODEC = StringIdentifiable.createCodec(BroomKind::values);

    private static final double TICKS_PER_SECOND = 20.0;

    private final String id;
    private final double topSpeed;
    private final double acceleration;
    private final float turn;
    private final double boost;

    BroomKind(String id, double topSpeed, double acceleration, float turn, double boost) {
        this.id = id;
        this.topSpeed = topSpeed;
        this.acceleration = acceleration;
        this.turn = turn;
        this.boost = boost;
    }

    public static BroomKind byIndex(int index) {
        return values()[MathHelper.clamp(index, 0, values().length - 1)];
    }

    @Override
    public String asString() {
        return id;
    }

    /** In level flight and without a boost, in blocks per second. */
    public double topSpeed() {
        return topSpeed;
    }

    /** The same in blocks per tick. */
    public double topStep() {
        return topSpeed / TICKS_PER_SECOND;
    }

    public double acceleration() {
        return acceleration;
    }

    /** How much of the way to where its pilot looks it turns in each tick, from 0 to 1. */
    public float turn() {
        return turn;
    }

    /** What a boost multiplies the top speed by. */
    public double boost() {
        return boost;
    }
}
