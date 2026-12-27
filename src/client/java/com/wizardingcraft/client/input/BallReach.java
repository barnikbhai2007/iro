package com.wizardingcraft.client.input;

import com.wizardingcraft.client.state.BallWatch;
import com.wizardingcraft.client.state.ClientMatchState;
import com.wizardingcraft.entity.galeball.FlyerEntity;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import com.wizardingcraft.galeball.Carrying;
import com.wizardingcraft.galeball.Reaching;
import com.wizardingcraft.house.House;
import com.wizardingcraft.network.payload.ReachPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

import java.util.Optional;

/**
 * What a player gets hold of if they close their hand now: the Straystar, the Cinder in the air, or the Cinder in the
 * arms of somebody else. This comes before anything their hand would do otherwise.
 */
public final class BallReach {
    /** The server measures again, and is a little more generous than that. */
    private static final double STAR = StraystarEntity.REACH + 0.6;
    /** The Cinder has to be in front of them. This is the cosine of the angle to the crosshair. */
    private static final double AHEAD = Math.cos(Math.toRadians(32.0));
    private static final double AT_HAND = 1.6;

    private BallReach() {
    }

    public static Optional<Entity> target(ClientPlayerEntity player) {
        if (player.isSpectator() || !player.isAlive()) {
            return Optional.empty();
        }
        Optional<Entity> star = BallWatch.star().filter(shy -> shy.middle().distanceTo(player.getEyePos()) <= STAR).map(shy -> shy);
        if (star.isPresent() || Carrying.has(player) || BallWatch.hasJustLetGo()) {
            return star;
        }
        Optional<Entity> free = BallWatch.cinder().filter(ball -> isInFront(player, ball, Reaching.FREE_BALL)).map(ball -> ball);
        return free.or(() -> BallWatch.carrier().filter(body -> isRival(player, body) && isInFront(player, body, Reaching.RIVAL)));
    }

    /** Which other players are rivals only the server knows, so they always count as one. */
    private static boolean isRival(ClientPlayerEntity player, Entity carrier) {
        Optional<House> own = ClientMatchState.ownHouse();
        return own.isPresent() && carrier != player && !(carrier instanceof FlyerEntity flyer && flyer.house() == own.get());
    }

    private static boolean isInFront(ClientPlayerEntity player, Entity target, double reach) {
        Vec3d way = target.getBoundingBox().getCenter().subtract(player.getEyePos());
        double distance = way.length();
        return distance <= AT_HAND || distance <= reach && way.dotProduct(player.getRotationVector()) >= AHEAD * distance;
    }

    /** @return whether there was something to grab */
    public static boolean grab(ClientPlayerEntity player) {
        Optional<Entity> target = target(player);
        target.ifPresent(entity -> {
            ClientPlayNetworking.send(ReachPayload.of(entity));
            player.swingHand(Hand.MAIN_HAND);
        });
        return target.isPresent();
    }
}
