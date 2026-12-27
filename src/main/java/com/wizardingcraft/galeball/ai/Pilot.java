package com.wizardingcraft.galeball.ai;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomInput;
import com.wizardingcraft.entity.galeball.BallEntity;
import com.wizardingcraft.entity.galeball.FlyerEntity;
import com.wizardingcraft.galeball.Carrying;
import com.wizardingcraft.galeball.CinderFlight;
import com.wizardingcraft.galeball.GaleballMatch;
import com.wizardingcraft.galeball.Position;
import com.wizardingcraft.galeball.Team;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Decides what a computer player does, one tick at a time. */
public abstract class Pilot {
    /** How fast the Cinder is thrown, in blocks per tick, and the hardest that anybody can throw it. */
    private static final double THROW_SPEED = 1.3;
    private static final double HARDEST_THROW = 1.95;
    /** A rival this close to the way of a ball gets it. */
    private static final double IN_THE_WAY = 2.4;

    protected final FlyerEntity me;

    protected Pilot(FlyerEntity me) {
        this.me = me;
    }

    public static Pilot of(FlyerEntity flyer, Position position) {
        return switch (position) {
            case STARGAZER -> new StargazerPilot(flyer);
            case RUNNER -> new RunnerPilot(flyer);
            case GATEKEEPER -> new GatekeeperPilot(flyer);
        };
    }

    /** What to do with the broom in this tick. The hands are used along the way. */
    public abstract BroomInput fly(GaleballMatch game, BroomEntity broom);

    protected static Vec3d bodyOf(LivingEntity somebody) {
        return somebody.getBoundingBox().getCenter();
    }

    protected Team team(GaleballMatch game) {
        return game.member(me).map(GaleballMatch.Member::team).orElse(game.home());
    }

    protected boolean carries(GaleballMatch game) {
        return game.carrier().filter(carrier -> carrier == me).isPresent();
    }

    /** Where the Cinder is, in the air or in somebody's arms. */
    protected Vec3d cinderSpot(GaleballMatch game) {
        return game.cinder().map(BallEntity::middle)
                .or(() -> game.carrier().map(Pilot::bodyOf))
                .orElseGet(() -> game.field().at(0.0, 8.0, 0.0));
    }

    protected Optional<LivingEntity> nearest(List<LivingEntity> bodies, Vec3d to) {
        return bodies.stream().min(Comparator.comparingDouble(body -> bodyOf(body).squaredDistanceTo(to)));
    }

    /** Whether a ball could fly there without a rival getting it. */
    protected boolean isFree(GaleballMatch game, Vec3d from, Vec3d to) {
        Vec3d way = to.subtract(from);
        double length = way.length();
        for (LivingEntity rival : game.others(me, false)) {
            double along = bodyOf(rival).subtract(from).dotProduct(way) / length;
            if (along > 1.0 && along < length && bodyOf(rival).distanceTo(from.add(way.multiply(along / length))) < IN_THE_WAY) {
                return false;
            }
        }
        return true;
    }

    /** The mate who could do most with the Cinder: far forward, on their own, and with nobody in between. */
    protected @Nullable LivingEntity findOpenMate(GaleballMatch game, double nearest, double farthest) {
        Team team = team(game);
        Vec3d here = bodyOf(me);
        LivingEntity best = null;
        double bestWorth = -1000.0;
        for (LivingEntity mate : game.others(me, true)) {
            Vec3d there = bodyOf(mate);
            double distance = there.distanceTo(here);
            boolean isRunner = !(mate instanceof FlyerEntity flyer) || flyer.position() == Position.RUNNER;
            if (!isRunner || distance < nearest || distance > farthest || !isFree(game, here, there)) {
                continue;
            }
            double room = nearest(game.others(me, false), there).map(rival -> bodyOf(rival).distanceTo(there)).orElse(20.0);
            double worth = game.field().locate(there).x * team.forwards() * 0.6 + Math.min(room, 14.0) - distance * 0.2;
            if (worth > bestWorth) {
                bestWorth = worth;
                best = mate;
            }
        }
        return best;
    }

    /** Throws to where a mate is going to be. */
    protected void passTo(LivingEntity mate) {
        Vec3d hand = me.getEyePos();
        int ticks = Math.max(5, MathHelper.ceil(bodyOf(mate).distanceTo(hand) / THROW_SPEED));
        throwAt(hand, bodyOf(mate).add(BallEntity.speedOf(mate).multiply(ticks * 0.85)), ticks);
    }

    /** Throws so that the Cinder is at a place after so many ticks. */
    protected void throwAt(Vec3d hand, Vec3d place, int ticks) {
        Vec3d velocity = CinderFlight.speedToReach(hand, place, ticks);
        if (velocity.length() > HARDEST_THROW) {
            velocity = velocity.normalize().multiply(HARDEST_THROW);
        }
        // Out of the arms and past the broom, or it would be caught again at once.
        Carrying.release(me, hand.add(velocity.normalize().multiply(0.6)), velocity);
        me.swingHand(Hand.MAIN_HAND);
    }
}
