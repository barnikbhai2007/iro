package com.wizardingcraft.config;

import java.util.Locale;
import java.util.Optional;

/** How many particles spell effects spawn on this client. */
public enum ParticleDensity {
    LOW(0.35F),
    MEDIUM(0.65F),
    HIGH(1.0F);

    private final float multiplier;

    ParticleDensity(float multiplier) {
        this.multiplier = multiplier;
    }

    /** Scales a full-quality particle count. Never drops an effect to nothing. */
    public int scale(int fullCount) {
        return fullCount <= 0 ? 0 : Math.max(1, Math.round(fullCount * multiplier));
    }

    public String configName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<ParticleDensity> byConfigName(String name) {
        for (ParticleDensity density : values()) {
            if (density.configName().equalsIgnoreCase(name.trim())) {
                return Optional.of(density);
            }
        }
        return Optional.empty();
    }
}
