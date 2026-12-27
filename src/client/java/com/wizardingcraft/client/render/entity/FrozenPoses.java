package com.wizardingcraft.client.render.entity;

import net.minecraft.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/** Creatures that stand as still as stone, and the moment each of them was caught in. */
public final class FrozenPoses {
    private static final Map<Integer, Float> CAUGHT_AT = new HashMap<>();

    private FrozenPoses() {
    }

    public static void freeze(Entity entity) {
        CAUGHT_AT.putIfAbsent(entity.getId(), (float) entity.age);
    }

    public static void thaw(int entityId) {
        CAUGHT_AT.remove(entityId);
    }

    /** The point of its idle animation to draw a creature at. */
    public static float progressOf(Entity entity, float usual) {
        return CAUGHT_AT.getOrDefault(entity.getId(), usual);
    }

    public static void reset() {
        CAUGHT_AT.clear();
    }
}
