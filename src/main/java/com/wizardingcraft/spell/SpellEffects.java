package com.wizardingcraft.spell;

import com.wizardingcraft.spell.effect.BellstrikeSpell;
import com.wizardingcraft.spell.effect.BreakwaterSpell;
import com.wizardingcraft.spell.effect.DriftgraspSpell;
import com.wizardingcraft.spell.effect.EclipseLanceSpell;
import com.wizardingcraft.spell.effect.FogstepSpell;
import com.wizardingcraft.spell.effect.HearthroarSpell;
import com.wizardingcraft.spell.effect.LanternWhaleSpell;
import com.wizardingcraft.spell.effect.LatchliftSpell;
import com.wizardingcraft.spell.effect.LodecallSpell;
import com.wizardingcraft.spell.effect.MendlightSpell;
import com.wizardingcraft.spell.effect.MirrorwardSpell;
import com.wizardingcraft.spell.effect.RimebindSpell;
import com.wizardingcraft.spell.effect.SafeHarborSpell;
import com.wizardingcraft.spell.effect.ShoreshatterSpell;
import com.wizardingcraft.spell.effect.SquallSpell;
import com.wizardingcraft.spell.effect.StonestillSpell;
import com.wizardingcraft.spell.effect.ThresherSpell;
import com.wizardingcraft.spell.effect.TomfoolerySpell;
import com.wizardingcraft.spell.effect.UnhandSpell;
import com.wizardingcraft.spell.effect.Wicklights;

import java.util.HashMap;
import java.util.Map;

/** Ties every spell to what it does. */
public final class SpellEffects {
    private static final Map<SpellDefinition, SpellEffect> EFFECTS = new HashMap<>();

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
        EFFECTS.put(SpellCatalog.LANTERN_WHALE, new LanternWhaleSpell());
        EFFECTS.put(SpellCatalog.SHORESHATTER, new ShoreshatterSpell());
        EFFECTS.put(SpellCatalog.FOGSTEP, new FogstepSpell());
        EFFECTS.put(SpellCatalog.LODECALL, new LodecallSpell());
        EFFECTS.put(SpellCatalog.SQUALL, new SquallSpell());
        EFFECTS.put(SpellCatalog.RIMEBIND, new RimebindSpell());
        EFFECTS.put(SpellCatalog.MENDLIGHT, new MendlightSpell());
        EFFECTS.put(SpellCatalog.TOMFOOLERY, new TomfoolerySpell());
        EFFECTS.put(SpellCatalog.THRESHER, new ThresherSpell());
        EFFECTS.put(SpellCatalog.ECLIPSE_LANCE, new EclipseLanceSpell());
    }

    private SpellEffects() {
    }

    public static SpellEffect of(SpellDefinition spell) {
        SpellEffect effect = EFFECTS.get(spell);
        if (effect == null) {
            throw new IllegalArgumentException(spell.id() + " does nothing");
        }
        return effect;
    }

    /** What a spell's bolt does when it lands. Only for spells that fire one. */
    public static BoltImpact impactOf(SpellDefinition spell) {
        if (of(spell) instanceof BoltImpact impact) {
            return impact;
        }
        throw new IllegalArgumentException(spell.id() + " has no bolt");
    }
}
