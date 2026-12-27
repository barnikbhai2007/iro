package com.wizardingcraft.spell;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.Locale;

/** The two pages of the spell wheel. */
public enum SpellPage {
    /** Attacks, wards and summons. */
    DUEL,
    /** Movement, utility, control and healing. */
    CRAFT;

    public MutableText displayName() {
        return Text.translatable("page.wizardingcraft." + name().toLowerCase(Locale.ROOT));
    }

    public SpellPage other() {
        return this == DUEL ? CRAFT : DUEL;
    }
}
