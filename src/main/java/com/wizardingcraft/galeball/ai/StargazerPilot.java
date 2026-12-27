package com.wizardingcraft.galeball.ai;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomInput;
import com.wizardingcraft.entity.galeball.FlyerEntity;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import com.wizardingcraft.galeball.GaleballField;
import com.wizardingcraft.galeball.GaleballMatch;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/** Circles high above the others until the Straystar shows itself, and then hunts it in earnest. */
final class StargazerPilot extends Pilot {
    private static final double LOOKOUT = 0.72;
    private static final double HUNT = 1.45;
    /** From here on the way in is not straight, because the star bolts from whoever comes straight at it. */
    private static final double CAREFUL = 13.0;
    private static final int GRAB_REST = 13;
    /** Their hand gets surer the longer they hunt. */
    private static final double LUCK_PER_TICK = 0.00012;
    private static final double MOST_LUCK = 0.3;
    /** At first they only find out how it moves. That leaves a player some time to get there first. */
    private static final int WARMS_UP = 260;

    private int hunting;
    private int grabRest;

    StargazerPilot(FlyerEntity me) {
        super(me);
    }

    @Override
    public BroomInput fly(GaleballMatch game, BroomEntity broom) {
        StraystarEntity star = game.star().orElse(null);
        if (star == null) {
            return keepLookout(game, broom);
        }
        hunting++;
        grabRest = Math.max(0, grabRest - 1);
        Vec3d here = bodyOf(me);
        Vec3d there = star.middle();
        double distance = here.distanceTo(there);
        me.watch(there);
        if (grabRest == 0 && star.isWithinReach(me)) {
            grabRest = GRAB_REST;
            me.swingHand(Hand.MAIN_HAND);
            if (me.getRandom().nextDouble() < Math.min(MOST_LUCK, (hunting - WARMS_UP) * LUCK_PER_TICK)) {
                star.catchBy(me);
            }
        }
        Vec3d lead = there.add(star.getVelocity().multiply(Math.min(16.0, distance / HUNT)));
        if (distance > 4.0 && distance < CAREFUL) {
            Vec3d side = lead.subtract(here).crossProduct(new Vec3d(0.0, 1.0, 0.0)).normalize();
            lead = lead.add(side.multiply(me.getId() % 2 == 0 ? 3.5 : -3.5));
        }
        double speed = distance > CAREFUL ? HUNT : Math.max(0.7, star.getVelocity().length() + 0.3);
        return Steering.race(game.field(), broom, Steering.within(game.field(), lead), speed);
    }

    private BroomInput keepLookout(GaleballMatch game, BroomEntity broom) {
        GaleballField field = game.field();
        int way = team(game).end();
        double angle = (me.age + me.getId() * 23) * 0.017;
        if (me.age % 40 == 0) {
            grabRest = me.getRandom().nextInt(3);
        }
        // They look here and there while they circle.
        me.watch(field.at(Math.cos(angle + grabRest * 2.0) * 25.0, 6.0 + grabRest * 5.0, Math.sin(angle + grabRest * 2.0) * 15.0));
        return Steering.race(field, broom, field.at(Math.cos(angle) * 27.0, 23.0 + Math.sin(angle * 1.7) * 3.0, Math.sin(angle) * way * 15.0), LOOKOUT);
    }
}
