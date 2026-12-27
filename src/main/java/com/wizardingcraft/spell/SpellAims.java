package com.wizardingcraft.spell;

import com.wizardingcraft.spell.effect.BreakwaterSpell;
import com.wizardingcraft.spell.effect.DriftgraspSpell;
import com.wizardingcraft.spell.effect.Kindling;
import com.wizardingcraft.spell.effect.LatchliftSpell;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * What each spell is made for. A click on a chest normally opens it and a click on a horse mounts it, even
 * with a wand in hand. A click on one of these casts the spell instead.
 */
public final class SpellAims {
    private SpellAims() {
    }

    public static boolean isMeantFor(SpellDefinition spell, World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (spell == SpellCatalog.LATCHLIFT) {
            return LatchliftSpell.hasLatch(state, world, pos);
        }
        if (spell == SpellCatalog.HEARTHROAR) {
            return Kindling.canCatch(state) || Kindling.canMelt(state);
        }
        if (spell == SpellCatalog.BREAKWATER) {
            return Kindling.isAlight(state) || BreakwaterSpell.hasRoom(state);
        }
        return false;
    }

    public static boolean isMeantFor(SpellDefinition spell, Entity target) {
        return spell == SpellCatalog.DRIFTGRASP && DriftgraspSpell.canLift(target);
    }
}
