package com.wizardingcraft.showcase;

import net.minecraft.util.StringIdentifiable;

/** What the sky can look like for a shot. */
public enum CinematicMood implements StringIdentifiable {
    GOLDEN_HOUR("golden_hour", 12_150, false),
    STARRY_NIGHT("starry_night", 18_000, false),
    STORM("storm", 12_500, true);

    @SuppressWarnings("deprecation")
    static final EnumCodec<CinematicMood> CODEC = StringIdentifiable.createCodec(CinematicMood::values);

    private final String name;
    private final int timeOfDay;
    private final boolean isStormy;

    CinematicMood(String name, int timeOfDay, boolean isStormy) {
        this.name = name;
        this.timeOfDay = timeOfDay;
        this.isStormy = isStormy;
    }

    public int timeOfDay() {
        return timeOfDay;
    }

    public boolean isStormy() {
        return isStormy;
    }

    @Override
    public String asString() {
        return name;
    }
}
