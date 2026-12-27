package com.wizardingcraft.spell;

/** What the use button does while a spell is selected. */
public enum CastMode {
    /** Casts once on press. */
    TAP,
    /** Casts on press and keeps going, draining mana, until released. */
    CHANNEL,
    /** Builds while held and casts on release. */
    CHARGE
}
