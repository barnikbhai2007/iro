package com.wizardingcraft.client.vfx.engine;

/** How wide and solid a ribbon is along its length, from 0 at its start to 1 at its end. */
@FunctionalInterface
public interface Taper {
    Taper NONE = t -> 1.0F;
    /** Opens quickly from a point, like light leaving a wand. */
    Taper START = t -> Math.min(1.0F, 0.15F + t * 6.0F);
    /** Grows out of nothing, like the tail behind something moving. */
    Taper TAIL = t -> t * (2.0F - t);
    /** Fades out at both ends. */
    Taper ENDS = t -> {
        float middle = 4.0F * t * (1.0F - t);
        return Math.min(1.0F, middle * 1.6F);
    };

    float at(float t);
}
