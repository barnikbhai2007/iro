package com.wizardingcraft.spell;

import com.wizardingcraft.spell.effect.BellstrikeSpell;
import com.wizardingcraft.spell.effect.BreakwaterSpell;
import com.wizardingcraft.spell.effect.DriftgraspSpell;
import com.wizardingcraft.spell.effect.HearthroarSpell;
import com.wizardingcraft.spell.effect.LatchliftSpell;
import com.wizardingcraft.spell.effect.MirrorwardSpell;
import com.wizardingcraft.spell.effect.SafeHarborSpell;
import com.wizardingcraft.spell.effect.StonestillSpell;
import com.wizardingcraft.spell.effect.UnhandSpell;
import com.wizardingcraft.spell.effect.Wicklights;

import java.util.HashMap;
import java.util.Map;

/** Ties every spell to what it does. */
public final class SpellEffects {
    private static final Map<SpellDefinition, SpellEffect> EFFECTS = new HashMap<>();
    /** For a spell nobody here has mastered yet. */
    private static final SpellEffect.Tap UNMASTERED = cast -> SpellCastResult.FIZZLE;

    static {
        EFFECTS.put(SpellCatalog.WICKLIGHT, new Wicklights());
        EFFECTS.put(SpellCatalog.UNHAND, new UnhandSpell());
        EFFECTS.put(SpellCatalog.BELLSTRIKE, new BellstrikeSpell());
        EFFECTS.put(SpellCatalog.DRIFTGRASP, new DriftgraspSpell());
        EFFECTS.put(SpellCatalog.MIRRORWARD, new MirrorwardSpell());
        EFFECTS.put(SpellCatalog.SAFE_HARBOR, new SafeHarborSpell());
        EFFECTS.put(SpellCatalog.HEARTHROAR, new HearthroarSpell());
        EFFECTS.put(SpellCatalog.BREAKWATER, new BreakwaterSpell());
        EFFECTS.put(SpellCatalog.LATCHLIFT, new LatchliftSpell());
        EFFECTS.put(SpellCatalog.STONESTILL, new StonestillSpell());
    }

    private SpellEffects() {
    }

    public static SpellEffect of(SpellDefinition spell) {
        return EFFECTS.getOrDefault(spell, UNMASTERED);
    }

    /** What a spell's bolt does when it lands. Only for spells that fire one. */
    public static BoltImpact impactOf(SpellDefinition spell) {
        if (of(spell) instanceof BoltImpact impact) {
            return impact;
        }
        throw new IllegalArgumentException(spell.id() + " has no bolt");
    }
}
