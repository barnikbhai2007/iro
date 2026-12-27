package com.wizardingcraft.spell;

import com.wizardingcraft.entity.spell.SpellBoltEntity;
import net.minecraft.util.math.Vec3d;

/** A caster that is not a player, such as a practice dummy. */
public interface SpellDuelist {
    /** Where its spells come from. For a player that is the tip of the wand. */
    Vec3d spellSource(float tickDelta);

    /** How often it pushes in a clash, per second. Players do that by clicking. */
    float clashPushes();

    /** Somebody's bolt has just been fired its way. A bolt sent back at once meets it halfway and locks with it. */
    void faceBolt(SpellBoltEntity bolt);
}
