package com.wizardingcraft.spell;

import net.minecraft.entity.Entity;
import org.jetbrains.annotations.Nullable;

/** An entity that takes note of the spells that reach it, whether or not they hurt. */
public interface SpellTarget {
    /** Called just before the spell does its work. */
    void struckBy(SpellDefinition spell, @Nullable Entity caster);

    static void tell(Entity target, SpellDefinition spell, @Nullable Entity caster) {
        if (target instanceof SpellTarget witness) {
            witness.struckBy(spell, caster);
        }
    }
}
