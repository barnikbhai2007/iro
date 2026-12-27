package com.wizardingcraft.clockwork;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StairMotionTest {
    private static final double HALF_WIDTH = 0.3;
    private static final int ALL = StairMotion.CYCLE_TICKS * StairMotion.DOCKS;

    private static double[] bearings(double time) {
        double[] bearings = new double[StairMotion.FLIGHTS];
        for (int flight = 0; flight < bearings.length; flight++) {
            bearings[flight] = StairMotion.bearing(flight, time);
        }
        return bearings;
    }

    private static boolean[] resting(double time) {
        boolean[] resting = new boolean[StairMotion.FLIGHTS];
        for (int flight = 0; flight < resting.length; flight++) {
            double swing = StairMotion.swing(flight, time);
            resting[flight] = swing <= 0.0 || swing >= 1.0;
        }
        return resting;
    }

    private static Vec3d on(int flight, double time, double out, double across) {
        double angle = Math.toRadians(StairMotion.bearing(flight, time));
        return new Vec3d(out * Math.sin(angle) + across * Math.cos(angle), StairMotion.floor(flight, out), -out * Math.cos(angle) + across * Math.sin(angle));
    }

    @Test
    void flightsTurnWithoutJumpsAndComeRoundAgain() {
        for (int flight = 0; flight < StairMotion.FLIGHTS; flight++) {
            double way = 0.0;
            for (int time = 0; time < ALL; time++) {
                double step = MathHelper.wrapDegrees(StairMotion.bearing(flight, time + 1) - StairMotion.bearing(flight, time));
                assertTrue(step >= -1.0E-9 && step < 4.0, "flight " + flight + " jumps by " + step + " degrees at " + time);
                way += step;
            }
            assertEquals(360.0, way, 1.0E-6);
        }
    }

    @Test
    void flightsNeverRunIntoEachOther() {
        for (int time = 0; time < ALL; time++) {
            for (int flight = 0; flight + 1 < StairMotion.FLIGHTS; flight++) {
                double apart = Math.abs(MathHelper.wrapDegrees(StairMotion.bearing(flight + 1, time) - StairMotion.bearing(flight, time)));
                assertTrue(apart > 25.0, "flights " + flight + " and " + (flight + 1) + " are only " + apart + " degrees apart at " + time);
            }
        }
    }

    @Test
    void oneFlightEndsWhereTheNextBegins() {
        assertEquals(0.0, StairMotion.floor(0, StairMotion.INNER));
        for (int flight = 0; flight + 1 < StairMotion.FLIGHTS; flight++) {
            double end = StairMotion.climbsOutwards(flight) ? StairMotion.OUTER : StairMotion.INNER;
            assertEquals(StairMotion.floor(flight, end), StairMotion.floor(flight + 1, end), 1.0E-9);
            assertEquals((flight + 1) * StairMotion.RISE, StairMotion.floor(flight, end), 1.0E-9);
        }
    }

    @Test
    void whoeverStandsOnAFlightIsCarriedByIt() {
        for (int flight = 0; flight < StairMotion.FLIGHTS; flight++) {
            assertEquals(flight, StairMotion.carrier(bearings(33.0), on(flight, 33.0, 6.0, 0.7), 0.0));
        }
        assertEquals(-1, StairMotion.carrier(bearings(33.0), new Vec3d(0.0, 30.0, 0.0), 0.0));
    }

    @Test
    void railingsHoldThoseWhoWalkAgainstThem() {
        Vec3d feet = on(0, 10.0, 6.5, 0.0);
        double angle = Math.toRadians(StairMotion.bearing(0, 10.0));
        Vec3d sideways = new Vec3d(2.0 * Math.cos(angle), 0.0, 2.0 * Math.sin(angle));
        Vec3d end = feet.add(StairMotion.guide(bearings(10.0), resting(10.0), feet, sideways, HALF_WIDTH, true));
        assertTrue(Math.abs(StairMotion.spot(0, StairMotion.bearing(0, 10.0), end.x, end.z).across()) < StairMotion.HALF_WIDTH);
        Vec3d flown = feet.add(StairMotion.guide(bearings(10.0), resting(10.0), feet, sideways, HALF_WIDTH, false));
        assertTrue(Math.abs(StairMotion.spot(0, StairMotion.bearing(0, 10.0), flown.x, flown.z).across()) > StairMotion.HALF_WIDTH, "somebody who flies is held");
    }

    @Test
    void oneCanWalkFromTheFootToTheTop() {
        double time = 5.0;
        Vec3d feet = on(0, time, StairMotion.INNER - 0.2, 0.0);
        double angle = Math.toRadians(StairMotion.bearing(0, time));
        for (int i = 0; i < 51; i++) {
            feet = feet.add(StairMotion.guide(bearings(time), resting(time), feet, new Vec3d(0.12 * Math.sin(angle), -0.08, -0.12 * Math.cos(angle)), HALF_WIDTH, true));
        }
        assertTrue(feet.y > StairMotion.RISE - 0.1, "after a while one is only at height " + feet.y);
        assertTrue(StairMotion.isGap(bearings(time), resting(time), 1, feet.x, feet.z, HALF_WIDTH), "the railing of the gallery is closed at the end of the flight");
        double moving = StairMotion.STARTS_AT + StairMotion.LAG_TICKS * 2 + StairMotion.SWING_TICKS / 2.0;
        Vec3d end = on(0, moving, StairMotion.OUTER, 0.0);
        assertFalse(StairMotion.isGap(bearings(moving), resting(moving), 1, end.x, end.z, HALF_WIDTH), "the railing is open while the flight swings");
    }
}
