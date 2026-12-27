package com.wizardingcraft.spell;

/** The drawings that can turn at the heart of a rune circle. */
public enum RuneCircle {
    /** Compass rose. Navigation, calling and general magic. */
    COMPASS,
    /** Interlaced rings around a lantern. Shields and shelters. */
    WARD,
    /** Tumblers around a keyhole. Doors and locks. */
    LOCK,
    /** Moons and waves. Healing and movement. */
    TIDE,
    /** Barbed star. Attacks. */
    STRIKE;

    private static final RuneCircle[] VALUES = values();

    /** Falls back to the compass for numbers that name no circle. */
    public static RuneCircle byIndex(int index) {
        return index >= 0 && index < VALUES.length ? VALUES[index] : COMPASS;
    }
}
