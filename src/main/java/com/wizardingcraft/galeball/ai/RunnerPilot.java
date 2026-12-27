package com.wizardingcraft.galeball.ai;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomInput;
import com.wizardingcraft.entity.galeball.BallEntity;
import com.wizardingcraft.entity.galeball.CinderEntity;
import com.wizardingcraft.entity.galeball.FlyerEntity;
import com.wizardingcraft.galeball.CinderFlight;
import com.wizardingcraft.galeball.GaleballField;
import com.wizardingcraft.galeball.GaleballMatch;
import com.wizardingcraft.galeball.Gate;
import com.wizardingcraft.galeball.GateKind;
import com.wizardingcraft.galeball.Position;
import com.wizardingcraft.galeball.Team;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** Goes after the Cinder, passes it and throws it at the gates. Without it, a Runner helps a mate or bothers a rival. */
final class RunnerPilot extends Pilot {
    private static final double CRUISE = 0.92;
    private static final double SPRINT = 1.28;

    /** From how far off the gates they throw, in blocks. */
    private static final double FARTHEST_THROW = 19.0;
    private static final double CLOSEST_THROW = 7.0;
    /** How long they hold the Cinder before they do anything with it, and when they run out of patience. */
    private static final int SETTLES = 14;
    private static final int IMPATIENT = 130;
    private static final double SHOT_SPEED = 1.45;
    private static final double PRESSED = 5.5;

    private static final double GRABS_FROM = 3.0;
    private static final double BESIDE = 2.2;
    private static final float GRAB_LUCK = 0.3F;
    private static final int GRAB_REST = 38;

    private @Nullable Gate goal;
    private int held;
    private int grabRest;
    private boolean turnsBack;

    RunnerPilot(FlyerEntity me) {
        super(me);
    }

    @Override
    public BroomInput fly(GaleballMatch game, BroomEntity broom) {
        grabRest = Math.max(0, grabRest - 1);
        if (!game.isLive()) {
            return circle(game, broom);
        }
        me.watch(cinderSpot(game));
        LivingEntity carrier = game.carrier().orElse(null);
        if (carrier == me) {
            held++;
            return attack(game, broom);
        }
        held = 0;
        goal = null;
        turnsBack = false;
        if (carrier == null) {
            return game.cinder().map(ball -> chase(game, broom, ball)).orElseGet(() -> wait(game, broom));
        }
        return game.areMates(me, carrier) ? support(game, broom, carrier) : defend(game, broom, carrier);
    }

    /** A lap of honour, for whoever won. */
    private BroomInput circle(GaleballMatch game, BroomEntity broom) {
        double angle = (me.age + number(game) * 60 + team(game).end() * 40) * 0.03;
        return Steering.race(game.field(), broom, game.field().at(Math.cos(angle) * 30.0, 11.0 + 3.0 * Math.sin(angle * 2.0), Math.sin(angle) * 17.0), CRUISE * 0.8);
    }

    private int number(GaleballMatch game) {
        return game.member(me).map(GaleballMatch.Member::number).orElse(0);
    }

    // With the Cinder.

    private BroomInput attack(GaleballMatch game, BroomEntity broom) {
        GaleballField field = game.field();
        Team team = team(game);
        if (goal == null) {
            goal = pickGate(field, team);
        }
        Vec3d here = field.locate(bodyOf(me));
        double left = GaleballField.MAST - here.x * team.forwards();
        LivingEntity threat = nearest(game.others(me, false), bodyOf(me)).orElse(null);
        double pressure = threat == null ? 50.0 : bodyOf(threat).distanceTo(bodyOf(me));

        if (held > SETTLES) {
            if (left > CLOSEST_THROW && left < FARTHEST_THROW && !turnsBack && mayShoot(game, goal, here, left)) {
                shoot(field, goal);
                return fallBack(field, broom, team);
            }
            boolean isStuck = pressure < PRESSED || held > IMPATIENT;
            if (isStuck && me.getRandom().nextInt(held > IMPATIENT ? 6 : 14) == 0) {
                LivingEntity mate = findOpenMate(game, 7.0, 34.0);
                if (mate != null) {
                    passTo(mate);
                    return fallBack(field, broom, team);
                }
            }
        }
        // Too close to throw: out to the side, and in again.
        if (left < CLOSEST_THROW) {
            turnsBack = true;
        } else if (left > 21.0) {
            turnsBack = false;
        }
        double weave = Math.sin((me.age + me.getId() * 31) * 0.05);
        Vec3d run;
        if (turnsBack) {
            run = field.at(team.forwards() * 14.0, 12.0, here.z >= 0.0 ? 17.0 : -17.0);
        } else {
            double height = MathHelper.lerp(MathHelper.clamp(1.0 - left / 70.0, 0.0, 1.0), 9.0, field.locate(goal.middle()).y);
            run = field.at(team.forwards() * (GaleballField.MAST - 9.0), height + weave * 2.0, weave * MathHelper.clamp(left * 0.35, 2.0, 15.0));
        }
        if (threat != null && pressure < 9.0) {
            run = dodge(run, threat);
        }
        return Steering.race(field, broom, Steering.within(field, run), pressure < 9.0 ? SPRINT : CRUISE);
    }

    private Gate pickGate(GaleballField field, Team team) {
        int draw = me.getRandom().nextInt(10);
        GateKind kind = draw < 4 ? GateKind.LOW : draw < 8 ? GateKind.MIDDLE : GateKind.CROWN;
        return new Gate(field, team.forwards(), kind);
    }

    /** From well in front, and past the Gatekeeper, unless there is no time to lose. */
    private boolean mayShoot(GaleballMatch game, Gate gate, Vec3d here, double left) {
        boolean inFront = Math.abs(here.z) < left * 1.1 + 1.0;
        if (!inFront || me.getRandom().nextInt(5) != 0) {
            return false;
        }
        if (isFree(game, me.getEyePos(), gate.middle()) || left < CLOSEST_THROW + 2.5) {
            return true;
        }
        goal = pickGate(game.field(), team(game));
        return false;
    }

    /** Aims well, but not perfectly. */
    private void shoot(GaleballField field, Gate gate) {
        double angle = me.getRandom().nextDouble() * Math.PI * 2.0;
        double miss = gate.kind().radius() * (0.25 + me.getRandom().nextDouble() * 0.95);
        Vec3d spot = gate.middle().add(field.way(0.0, Math.sin(angle) * miss, Math.cos(angle) * miss));
        Vec3d hand = me.getEyePos();
        throwAt(hand, spot, Math.max(4, MathHelper.ceil(spot.distanceTo(hand) / SHOT_SPEED)));
    }

    private BroomInput fallBack(GaleballField field, BroomEntity broom, Team team) {
        return Steering.race(field, broom, field.at(-team.forwards() * 4.0, 10.0, field.locate(bodyOf(me)).z), CRUISE);
    }

    /** Turns off to the side on which the rival is not. */
    private Vec3d dodge(Vec3d run, LivingEntity threat) {
        Vec3d ahead = run.subtract(bodyOf(me)).normalize();
        Vec3d theirs = bodyOf(threat).subtract(bodyOf(me));
        if (theirs.dotProduct(ahead) < 0.0) {
            return run;
        }
        Vec3d side = theirs.subtract(ahead.multiply(theirs.dotProduct(ahead)));
        Vec3d away = side.lengthSquared() < 0.01 ? new Vec3d(-ahead.z, 0.3, ahead.x) : side.normalize().negate();
        return bodyOf(me).add(ahead.multiply(9.0)).add(away.multiply(7.0));
    }

    // Without it.

    private BroomInput wait(GaleballMatch game, BroomEntity broom) {
        Team team = team(game);
        Vec3d spot = game.field().at(-team.forwards() * 9.0, 9.0, number(game) == 0 ? -7.0 : 7.0);
        if (bodyOf(me).squaredDistanceTo(spot) > 90.0) {
            return Steering.race(game.field(), broom, spot, CRUISE);
        }
        return Steering.hover(broom, spot, game.field().at(0.0, 4.0, 0.0), 0.5);
    }

    /** Works out where it can meet the ball. Whoever of the team gets there first goes, the others get into position. */
    private BroomInput chase(GaleballMatch game, BroomEntity broom, CinderEntity ball) {
        Vec3d at = ball.middle();
        Vec3d speed = ball.getVelocity();
        Vec3d meeting = at;
        int needed = 0;
        for (int ticks = 1; ticks <= 70; ticks++) {
            speed = CinderFlight.step(speed);
            at = at.add(speed);
            if (game.field().locate(at).y < 0.4) {
                at = new Vec3d(at.x, game.field().center().getY() + 0.4, at.z);
                speed = speed.multiply(0.8, -0.4, 0.8);
            }
            meeting = at;
            needed = ticks;
            if (bodyOf(me).distanceTo(at) < ticks * SPRINT * 0.85 + 1.0) {
                break;
            }
        }
        double mine = bodyOf(me).distanceTo(meeting);
        Vec3d there = meeting;
        boolean isMine = game.others(me, true).stream()
                .filter(mate -> game.member(mate).filter(member -> member.position() == Position.RUNNER).isPresent())
                .noneMatch(mate -> bodyOf(mate).distanceTo(there) < mine - 1.0);
        if (isMine) {
            double pace = needed > 12 && mine < needed * CRUISE ? CRUISE : SPRINT;
            return Steering.race(game.field(), broom, meeting.add(0.0, -0.2, 0.0), mine < 4.0 ? Math.min(pace, 0.45 + mine * 0.15) : pace);
        }
        Team team = team(game);
        Vec3d spot = game.field().locate(meeting);
        double side = spot.z > 0.0 ? -9.0 : 9.0;
        return Steering.race(game.field(), broom, Steering.within(game.field(), game.field().at(spot.x - team.end() * 8.0, Math.max(6.0, spot.y), spot.z + side)), CRUISE);
    }

    /** Flies along on the other side, a little ahead, open for a pass. */
    private BroomInput support(GaleballMatch game, BroomEntity broom, LivingEntity carrier) {
        Team team = team(game);
        Vec3d spot = game.field().locate(bodyOf(carrier));
        double ahead = MathHelper.clamp(spot.x * team.forwards() + 10.0, -20.0, 31.0) * team.forwards();
        double side = spot.z > 0.0 ? -11.0 : 11.0;
        double sway = Math.sin((me.age + me.getId() * 17) * 0.06) * 4.0;
        Vec3d open = game.field().at(ahead, MathHelper.clamp(spot.y + sway, 6.0, 24.0), side + sway);
        return Steering.race(game.field(), broom, Steering.within(game.field(), open), bodyOf(me).distanceTo(open) > 14.0 ? SPRINT : CRUISE);
    }

    /** The closer one goes for the carrier. The other gets between them and the gates. */
    private BroomInput defend(GaleballMatch game, BroomEntity broom, LivingEntity carrier) {
        Vec3d theirs = bodyOf(carrier);
        double distance = bodyOf(me).distanceTo(theirs);
        if (distance < GRABS_FROM && grabRest == 0) {
            grabRest = GRAB_REST;
            game.tackle(me, carrier, GRAB_LUCK);
        }
        boolean isClosest = game.all(team(game), Position.RUNNER).stream().noneMatch(mate -> mate != me && bodyOf(mate).distanceTo(theirs) < distance);
        if (isClosest) {
            // Beside them, on the side it comes from, and not right into them.
            Vec3d run = BallEntity.speedOf(carrier);
            Vec3d across = new Vec3d(-run.z, 0.0, run.x);
            Vec3d aside = across.lengthSquared() < 1.0E-4 ? bodyOf(me).subtract(theirs) : across.multiply(across.dotProduct(bodyOf(me).subtract(theirs)) < 0.0 ? -1.0 : 1.0);
            Vec3d lead = theirs.add(run.multiply(Math.min(14.0, distance / SPRINT))).add(aside.normalize().multiply(BESIDE));
            return Steering.race(game.field(), broom, Steering.within(game.field(), lead), grabRest > GRAB_REST / 2 ? CRUISE * 0.8 : SPRINT);
        }
        Vec3d gates = game.field().at(team(game).end() * (GaleballField.MAST - 8.0), 14.0, 0.0);
        return Steering.race(game.field(), broom, theirs.lerp(gates, distance < 10.0 ? 0.25 : 0.45), CRUISE);
    }
}
