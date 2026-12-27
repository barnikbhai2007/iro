package com.wizardingcraft.galeball;

import com.wizardingcraft.entity.galeball.CinderEntity;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/** What a player gets hold of when they close their hand. Their client says at what, and this has the last word. */
public final class Reaching {
    /** From the eyes to the Cinder while it flies free, and to a rival who carries it. */
    public static final double FREE_BALL = 4.5;
    public static final double RIVAL = 3.4;
    /** What is on its way for a moment may be a little further off by the time the server hears of it. */
    private static final double LENIENCY = 1.8;
    private static final float SNATCH = 0.6F;

    private Reaching() {
    }

    public static void reach(ServerPlayerEntity player, int entityId) {
        Entity target = player.getWorld().getEntityById(entityId);
        if (target == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        double distance = target.getBoundingBox().getCenter().distanceTo(player.getEyePos());
        if (target instanceof StraystarEntity star) {
            star.catchBy(player);
        } else if (target instanceof CinderEntity ball && distance <= FREE_BALL + LENIENCY) {
            ball.giveTo(player);
        } else if (target instanceof LivingEntity carrier && distance <= RIVAL + LENIENCY) {
            Matches.of(player).ifPresent(game -> game.tackle(player, carrier, SNATCH));
        }
    }
}
