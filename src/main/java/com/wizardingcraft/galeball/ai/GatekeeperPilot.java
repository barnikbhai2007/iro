package com.wizardingcraft.galeball.ai;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomInput;
import com.wizardingcraft.entity.galeball.CinderEntity;
import com.wizardingcraft.entity.galeball.FlyerEntity;
import com.wizardingcraft.galeball.CinderFlight;
import com.wizardingcraft.galeball.GaleballField;
import com.wizardingcraft.galeball.GaleballMatch;
import com.wizardingcraft.galeball.Gate;
import com.wizardingcraft.galeball.GateKind;
import com.wizardingcraft.galeball.Team;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** Hovers in front of the three gates, up and down with the Cinder, and gets in the way of whatever is thrown at them. */
final class GatekeeperPilot extends Pilot {
    private static final double IN_FRONT = 2.6;
    private static final double SPEED = 0.46;
    private static final double DASH = 0.62;
    /** It takes them a moment to see where a throw is going. */
    private static final int REACTION = 5;
    private static final double LOWEST = 9.5;
    private static final double HIGHEST = 25.0;
    private static final double WIDEST = 4.5;
    private static final int HOLDS = 24;
    private static final int GIVES_UP_WAITING = 70;
    /** A ball that drops this close to the mast is theirs to fetch. */
    private static final double AREA = 13.0;

    private int held;

    GatekeeperPilot(FlyerEntity me) {
        super(me);
    }

    @Override
    public BroomInput fly(GaleballMatch game, BroomEntity broom) {
        Team team = team(game);
        GaleballField field = game.field();
        Vec3d danger = cinderSpot(game);
        me.watch(danger);
        if (carries(game)) {
            me.watch(field.at(0.0, 12.0, 0.0));
            clear(game, team);
            return Steering.hover(broom, post(field, team, field.at(0.0, 14.0, 0.0)), field.at(0.0, 12.0, 0.0), SPEED);
        }
        held = 0;
        CinderEntity ball = game.cinder().orElse(null);
        if (ball != null) {
            Vec3d spot = field.locate(ball.middle());
            boolean isLoose = Math.abs(spot.x - team.end() * GaleballField.MAST) < AREA && Math.abs(spot.z) < AREA && ball.getVelocity().length() < 0.4;
            if (isLoose) {
                return Steering.race(field, broom, ball.middle(), 0.7);
            }
            Vec3d save = ball.age > REACTION ? whereItCrosses(field, team, ball) : null;
            if (save != null) {
                return Steering.hover(broom, save, ball.middle(), DASH);
            }
        }
        return Steering.hover(broom, post(field, team, danger), danger, SPEED);
    }

    /** Looks for somebody to throw to. After a while anybody will do. */
    private void clear(GaleballMatch game, Team team) {
        if (++held < HOLDS) {
            return;
        }
        LivingEntity mate = findOpenMate(game, 6.0, 48.0);
        if (mate != null) {
            passTo(mate);
        } else if (held > GIVES_UP_WAITING) {
            Vec3d far = game.field().at(team.forwards() * 2.0, 10.0, me.getRandom().nextBoolean() ? 14.0 : -14.0);
            throwAt(me.getEyePos(), far, 30);
        }
    }

    /** On the line between the danger and the gate that it threatens most, or drifting up and down while it is far off. */
    private Vec3d post(GaleballField field, Team team, Vec3d danger) {
        Vec3d spot = field.locate(danger);
        double far = Math.abs(spot.x - team.end() * GaleballField.MAST);
        double low = heightOf(field, GateKind.LOW);
        double high = heightOf(field, GateKind.CROWN);
        double threatened = MathHelper.clampedLerp(low, high, (spot.y - 5.0) / 20.0);
        double roams = (low + high) / 2.0 + Math.sin(me.age * 0.045) * 4.5;
        double height = MathHelper.clampedLerp(threatened, roams, (far - 24.0) / 16.0);
        return field.at(team.end() * (GaleballField.MAST - IN_FRONT), height, MathHelper.clamp(spot.z * 0.09, -1.6, 1.6));
    }

    private static double heightOf(GaleballField field, GateKind kind) {
        return field.locate(new Gate(field, 1, kind).middle()).y;
    }

    /** Where the ball will come past the gates, if it does. */
    private @Nullable Vec3d whereItCrosses(GaleballField field, Team team, CinderEntity ball) {
        double plane = GaleballField.MAST - IN_FRONT;
        Vec3d at = ball.middle();
        Vec3d speed = ball.getVelocity();
        for (int ticks = 0; ticks < 45; ticks++) {
            speed = CinderFlight.step(speed);
            at = at.add(speed);
            Vec3d spot = field.locate(at);
            if (spot.x * team.end() >= plane) {
                boolean isClose = Math.abs(spot.z) < WIDEST && spot.y > LOWEST - 2.0 && spot.y < HIGHEST + 2.0;
                return isClose ? field.at(team.end() * plane, MathHelper.clamp(spot.y, LOWEST, HIGHEST), spot.z) : null;
            }
        }
        return null;
    }
}
