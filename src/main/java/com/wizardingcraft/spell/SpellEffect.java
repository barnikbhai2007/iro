package com.wizardingcraft.spell;

import org.jetbrains.annotations.Nullable;

/** What a spell does to the world. There is one kind for each way of casting. */
public sealed interface SpellEffect {
    /** Happens as soon as the key is pressed. */
    @FunctionalInterface
    non-sealed interface Tap extends SpellEffect {
        SpellCastResult cast(SpellCastContext cast);
    }

    /** Goes on for as long as the key is held. */
    @FunctionalInterface
    non-sealed interface Channel extends SpellEffect {
        /** @return null if there was nothing to take hold of */
        @Nullable HeldSpell begin(SpellCastContext cast);
    }

    /** Gathers while the key is held and happens when it is let go. */
    non-sealed interface Charge extends SpellEffect {
        /** Shows the magic gathering. */
        HeldSpell gather(SpellCastContext cast);

        /** @param cast knows how long the key was held */
        SpellCastResult release(SpellCastContext cast);
    }
}
