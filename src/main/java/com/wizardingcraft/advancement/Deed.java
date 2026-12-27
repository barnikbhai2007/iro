package com.wizardingcraft.advancement;

import com.wizardingcraft.registry.ModCriteria;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.StringIdentifiable;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Whatever deserves an advancement and that the game itself knows nothing about. */
public enum Deed implements StringIdentifiable {
    LEARNED_SPELL,
    KNOWS_EVERY_SPELL,
    WON_CLASH,
    BREWED,
    KINDLED,
    WON_MATCH,
    CAUGHT_STRAYSTAR,
    TRAVELLED_BY_WELL,
    PUFFIN_DELIVERED,
    MIRRORED_STARE;

    @SuppressWarnings("deprecation")
    public static final EnumCodec<Deed> CODEC = StringIdentifiable.createCodec(Deed::values);

    private final String name = name().toLowerCase(Locale.ROOT);

    /** @param doer whoever did it. Nothing happens if that is no player */
    public void by(@Nullable Entity doer) {
        if (doer instanceof ServerPlayerEntity player) {
            ModCriteria.DEED.trigger(player, this);
        }
    }

    @Override
    public String asString() {
        return name;
    }
}
