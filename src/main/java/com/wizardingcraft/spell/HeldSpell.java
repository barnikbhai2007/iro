package com.wizardingcraft.spell;

/** One spell while it is being held. The context passed in always has the caster's latest aim. */
public interface HeldSpell {
    /** Called every tick. Returns false once it cannot go on, for example because its target is gone. */
    boolean tick(SpellCastContext cast, int heldTicks);

    /** Called once when it is over, whether the caster let go or was interrupted. */
    void end(SpellCastContext cast, int heldTicks);

    /** A held spell the caster can adjust with the mouse wheel. */
    interface Scrollable extends HeldSpell {
        void scroll(int steps);
    }
}
