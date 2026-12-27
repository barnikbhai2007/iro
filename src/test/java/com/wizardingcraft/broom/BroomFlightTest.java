package com.wizardingcraft.broom;

import com.wizardingcraft.broom.BroomFlight.Motion;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BroomFlightTest {
    private static final double TICKS_PER_SECOND = 20.0;
    private static final Motion STILL = new Motion(Vec3d.ZERO, 0.0F, 0.0F);

    private static Motion fly(BroomKind kind, Motion motion, BroomInput input, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            motion = BroomFlight.step(kind, motion, input, 1.0);
        }
        return motion;
    }

    private static BroomInput ahead(boolean boost) {
        return new BroomInput(0.0F, 0.0F, 1.0F, false, boost);
    }

    private static double speedOf(Motion motion) {
        return motion.velocity().length() * TICKS_PER_SECOND;
    }

    @Test
    void theThreeBroomsReachTheirTopSpeeds() {
        assertEquals(16.0, speedOf(fly(BroomKind.SANDPIPER, STILL, ahead(false), 200)), 0.05);
        assertEquals(23.0, speedOf(fly(BroomKind.STORMPETREL, STILL, ahead(false), 200)), 0.05);
        assertEquals(31.0, speedOf(fly(BroomKind.PEREGRINE, STILL, ahead(false), 200)), 0.05);
    }

    @Test
    void aBoostMakesThemFasterByTheirOwnFactor() {
        assertEquals(16.0 * 1.3, speedOf(fly(BroomKind.SANDPIPER, STILL, ahead(true), 200)), 0.05);
        assertEquals(23.0 * 1.45, speedOf(fly(BroomKind.STORMPETREL, STILL, ahead(true), 200)), 0.05);
        assertEquals(31.0 * 1.6, speedOf(fly(BroomKind.PEREGRINE, STILL, ahead(true), 200)), 0.05);
    }

    @Test
    void theBoostWearsOffWithoutAJolt() {
        for (BroomKind kind : BroomKind.values()) {
            Motion boosted = fly(kind, STILL, ahead(true), 200);
            Motion next = fly(kind, boosted, ahead(false), 1);
            assertTrue(speedOf(next) > speedOf(boosted) * 0.9, "it should not stop dead");
            assertEquals(kind.topSpeed(), speedOf(fly(kind, next, ahead(false), 100)), 0.05);
        }
    }

    @Test
    void brakingStopsItWithinTwoSeconds() {
        for (BroomKind kind : BroomKind.values()) {
            Motion fast = fly(kind, STILL, ahead(true), 200);
            Motion stopped = fly(kind, fast, new BroomInput(0.0F, 0.0F, -1.0F, false, false), 40);
            assertEquals(0.0, stopped.velocity().length(), 1.0E-9);
        }
    }

    @Test
    void itHoversWithoutSinking() {
        for (BroomKind kind : BroomKind.values()) {
            Motion hovering = fly(kind, STILL, new BroomInput(60.0F, 0.0F, 0.0F, false, false), 60);
            assertEquals(0.0, hovering.velocity().length(), 1.0E-9);
            assertEquals(0.0F, hovering.pitch(), 1.0E-3F, "looking down while it hovers should not tip it over");
        }
    }

    @Test
    void itClimbsAndDivesWhereItsPilotLooks() {
        for (BroomKind kind : BroomKind.values()) {
            assertTrue(fly(kind, STILL, new BroomInput(-45.0F, 0.0F, 1.0F, false, false), 60).velocity().y > 0.3);
            assertTrue(fly(kind, STILL, new BroomInput(45.0F, 0.0F, 1.0F, false, false), 60).velocity().y < -0.3);
        }
    }

    @Test
    void theHoverLiftRaisesItOnTheSpot() {
        for (BroomKind kind : BroomKind.values()) {
            Motion rising = fly(kind, STILL, new BroomInput(0.0F, 0.0F, 0.0F, true, false), 40);
            assertTrue(rising.velocity().y > 0.15, "it should rise");
            assertEquals(0.0, rising.velocity().horizontalLength(), 1.0E-9);
            assertEquals(0.0, fly(kind, rising, BroomInput.NONE, 60).velocity().y, 0.01, "it should stop again without the lift");
        }
    }

    @Test
    void betterBroomsAreQuickerOffTheMarkAndTurnTighter() {
        BroomInput turned = new BroomInput(0.0F, 90.0F, 1.0F, false, false);
        for (int i = 1; i < BroomKind.values().length; i++) {
            BroomKind slower = BroomKind.values()[i - 1];
            BroomKind faster = BroomKind.values()[i];
            assertTrue(speedOf(fly(faster, STILL, ahead(false), 10)) > speedOf(fly(slower, STILL, ahead(false), 10)));
            assertTrue(fly(faster, STILL, turned, 5).yaw() > fly(slower, STILL, turned, 5).yaw());
        }
    }

    @Test
    void itTakesTheShortWayRound() {
        Motion facing = new Motion(Vec3d.ZERO, 0.0F, 170.0F);
        Motion turned = fly(BroomKind.PEREGRINE, facing, new BroomInput(0.0F, -170.0F, 1.0F, false, false), 60);
        assertEquals(190.0F, turned.yaw(), 0.01F);
    }

    @Test
    void aKnockedBroomIsSlowToAnswer() {
        BroomInput turned = new BroomInput(0.0F, 90.0F, 1.0F, false, false);
        Motion steady = BroomFlight.step(BroomKind.STORMPETREL, STILL, turned, 1.0);
        Motion shaken = BroomFlight.step(BroomKind.STORMPETREL, STILL, turned, 0.25);
        assertTrue(shaken.yaw() < steady.yaw() * 0.5F);
    }
}
