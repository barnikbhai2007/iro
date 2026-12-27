package com.wizardingcraft.spell;

/** How a listener dealt with a cast. */
public enum SpellCastResult {
    /** The spell took effect: spend the mana and start the cooldown. */
    SUCCESS,
    /** The spell was handled but fizzled, for example with no target in range. Costs nothing. */
    FIZZLE,
    /** Not this listener's spell. */
    PASS
}
