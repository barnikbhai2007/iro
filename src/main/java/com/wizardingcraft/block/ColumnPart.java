package com.wizardingcraft.block;

import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

/** The pieces of a Tide-Column. */
public enum ColumnPart implements StringIdentifiable {
    LOWER,
    MIDDLE,
    UPPER;

    static ColumnPart between(boolean below, boolean above) {
        return !below ? LOWER : above ? MIDDLE : UPPER;
    }

    @Override
    public String asString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
