package com.wizardingcraft.spell;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

/**
 * Called on the server once a cast has passed every check and before it does anything. The first
 * listener that does not return {@link SpellCastResult#PASS} decides the outcome. If they all pass, the
 * spell does what it normally does.
 */
@FunctionalInterface
public interface SpellCastCallback {
    Event<SpellCastCallback> EVENT = EventFactory.createArrayBacked(SpellCastCallback.class, listeners -> context -> {
        for (SpellCastCallback listener : listeners) {
            SpellCastResult result = listener.onCast(context);
            if (result != SpellCastResult.PASS) {
                return result;
            }
        }
        return SpellCastResult.PASS;
    });

    SpellCastResult onCast(SpellCastContext context);
}
