package com.wizardingcraft.spell;

/** How a cast went. */
public enum SpellCastResult {
    /** The spell took effect: spend the mana and start the cooldown. */
    SUCCESS,
    /** The spell took effect but asks for no mana, such as putting out a light. Starts the cooldown. */
    FREE,
    /** The spell was handled but fizzled, for example with no target in range. Costs nothing. */
    FIZZLE,
    /** Not this listener's spell. */
    PASS
}
