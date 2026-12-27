package com.wizardingcraft.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.dynamic.Codecs;

/**
 * A spell resting after use, measured in world time so it keeps counting while a player is offline.
 */
public record SpellCooldown(long startedAt, int durationTicks) {
    public static final Codec<SpellCooldown> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("started_at").forGetter(SpellCooldown::startedAt),
            Codecs.POSITIVE_INT.fieldOf("duration").forGetter(SpellCooldown::durationTicks)
    ).apply(instance, SpellCooldown::new));

    /** Ticks left, or zero once over. A start in the future means the world was rolled back. */
    public int remaining(long now) {
        long elapsed = now - startedAt;
        return elapsed < 0 ? 0 : (int) Math.max(0L, durationTicks - elapsed);
    }

    public boolean isActive(long now) {
        return remaining(now) > 0;
    }
}
