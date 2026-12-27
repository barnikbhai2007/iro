package com.wizardingcraft.spell;

import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Why the server turned a cast down. */
public enum CastRefusal {
    NO_WAND("no_wand"),
    NOT_LEARNED("not_learned"),
    FORBIDDEN("forbidden"),
    STILLED("stilled"),
    ON_COOLDOWN("on_cooldown"),
    NOT_ENOUGH_MANA("not_enough_mana");

    private final String key;

    CastRefusal(String key) {
        this.key = key;
    }

    public Text message(SpellDefinition spell) {
        return Text.translatable("cast.wizardingcraft.refused." + key, spell.displayName()).formatted(Formatting.GRAY);
    }
}
