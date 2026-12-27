package com.wizardingcraft.entity.creature;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WyrmTrailTest {
    private static final int PIECES = 8;
    private static final double FIRST = 1.0;
    private static final double APART = 1.1;

    private static WyrmTrail trail() {
        return new WyrmTrail(FIRST + PIECES * APART);
    }

    @Test
    void theBodyStartsStraightBehindTheHead() {
        WyrmTrail trail = trail();
        trail.stretch(new Vec3d(3.0, 1.0, 5.0), new Vec3d(0.0, 0.0, -1.0));
        Vec3d[] pieces = trail.pieces(PIECES, FIRST, APART);
        for (int i = 0; i < PIECES; i++) {
            assertEquals(5.0 - FIRST - i * APART, pieces[i].z, 1.0E-6, "piece " + i);
            assertEquals(3.0, pieces[i].x, 1.0E-6);
        }
    }

    @Test
    void theBodyGoesWhereTheHeadHasBeen() {
        WyrmTrail trail = trail();
        double radius = 6.0;
        trail.stretch(new Vec3d(radius, 0.0, 0.0), new Vec3d(0.0, 0.0, -1.0));
        double angle = 0.0;
        for (int tick = 0; tick < 200; tick++) {
            angle += 0.33 / radius;
            trail.follow(new Vec3d(radius * Math.cos(angle), 0.0, radius * Math.sin(angle)));
        }
        Vec3d[] pieces = trail.pieces(PIECES, FIRST, APART);
        Vec3d front = new Vec3d(radius * Math.cos(angle), 0.0, radius * Math.sin(angle));
        for (int i = 0; i < PIECES; i++) {
            assertEquals(radius, pieces[i].length(), 0.6, "piece " + i + " should be on the circle");
            double gap = pieces[i].distanceTo(front);
            assertTrue(gap > 0.85 * (i == 0 ? FIRST : APART) && gap <= APART + 1.0E-6, "gap before piece " + i + ": " + gap);
            front = pieces[i];
        }
    }

    @Test
    void afterAJumpToAnotherPlaceTheBodyIsThereToo() {
        WyrmTrail trail = trail();
        trail.stretch(Vec3d.ZERO, new Vec3d(0.0, 0.0, -1.0));
        Vec3d far = new Vec3d(200.0, 30.0, -80.0);
        trail.follow(far);
        for (Vec3d piece : trail.pieces(PIECES, FIRST, APART)) {
            assertTrue(piece.distanceTo(far) < FIRST + PIECES * APART + 0.5, "left behind at " + piece);
        }
    }

    @Test
    void theNeckSwingsRoundBehindAHeadThatTurnsOnTheSpot() {
        WyrmTrail trail = trail();
        trail.stretch(Vec3d.ZERO, new Vec3d(0.0, 0.0, -1.0));
        Vec3d tail = trail.pieces(PIECES, FIRST, APART)[PIECES - 1];
        for (int tick = 0; tick < 18; tick++) {
            trail.turn(10.0F, place -> place.y);
            trail.follow(Vec3d.ZERO);
        }
        Vec3d[] pieces = trail.pieces(PIECES, FIRST, APART);
        assertTrue(pieces[0].z > 0.5 * FIRST, "it now looks north, so its neck should be in the south: " + pieces[0]);
        assertTrue(pieces[PIECES - 1].z < -1.0, "the tail should still be in the north: " + pieces[PIECES - 1]);
        assertTrue(pieces[PIECES - 1].distanceTo(tail) < 6.0, "the tail should not fly about: " + pieces[PIECES - 1]);
        Vec3d front = Vec3d.ZERO;
        for (int i = 0; i < PIECES; i++) {
            assertTrue(pieces[i].distanceTo(front) <= APART + 1.0E-6, "a gap before piece " + i);
            front = pieces[i];
        }
    }

    @Test
    void whatHangsInTheAirSinksToTheGround() {
        WyrmTrail trail = trail();
        trail.stretch(new Vec3d(0.0, 5.0, 0.0), new Vec3d(0.0, 0.0, -1.0));
        for (int tick = 0; tick < 40; tick++) {
            trail.settle(0.3, place -> 0.0);
        }
        Vec3d[] pieces = trail.pieces(PIECES, FIRST, APART);
        assertEquals(0.0, pieces[PIECES - 1].y, 1.0E-6);
    }
}
