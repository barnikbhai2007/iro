package com.wizardingcraft.galeball;

import com.wizardingcraft.entity.galeball.StarPath;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How the Cinder falls and how the Straystar curves. */
class BallFlightTest {
    private static final Vec3d AHEAD = new Vec3d(0.0, 0.0, 1.0);

    @Test
    void aPassArrivesWhereItWasMeantToGo() {
        Vec3d from = new Vec3d(3.0, 20.0, -2.0);
        for (Vec3d to : List.of(new Vec3d(18.0, 17.0, -9.0), new Vec3d(3.0, 31.0, -2.0), new Vec3d(-30.0, 20.0, 6.0))) {
            for (int ticks = 1; ticks <= 60; ticks++) {
                Vec3d arrives = CinderFlight.placeAfter(from, CinderFlight.speedToReach(from, to, ticks), ticks);
                assertTrue(arrives.distanceTo(to) < 1.0E-6, "after " + ticks + " ticks it is at " + arrives);
            }
        }
    }

    @Test
    void windingUpLongerMakesAThrowHarder() {
        assertEquals(0.0F, CinderFlight.powerAfter(0.0F));
        assertEquals(1.0F, CinderFlight.powerAfter(CinderFlight.FULL_CHARGE_TICKS));
        assertEquals(1.0F, CinderFlight.powerAfter(500.0F), "nobody throws harder than that");
        for (int ticks = 1; ticks <= CinderFlight.FULL_CHARGE_TICKS; ticks++) {
            double harder = CinderFlight.launch(AHEAD, Vec3d.ZERO, CinderFlight.powerAfter(ticks)).length();
            double before = CinderFlight.launch(AHEAD, Vec3d.ZERO, CinderFlight.powerAfter(ticks - 1)).length();
            assertTrue(harder > before);
        }
    }

    @Test
    void theThrowersOwnSpeedGoesAlong() {
        Vec3d standing = CinderFlight.launch(AHEAD, Vec3d.ZERO, 1.0F);
        assertTrue(CinderFlight.launch(AHEAD, AHEAD, 1.0F).length() > standing.length() + 0.5);
        assertTrue(CinderFlight.launch(AHEAD, new Vec3d(1.0, 0.0, 0.0), 1.0F).x > 0.5);
    }

    @Test
    void theStarStartsOnTheWayItIsToldTo() {
        Vec3d start = new Vec3d(5.0, 12.0, 5.0);
        Vec3d heading = new Vec3d(0.0, 1.0, 0.0);
        Supplier<Vec3d> next = cloud(3L);
        Vec3d step = new StarPath(start, heading, next).advance(0.2, next).subtract(start);
        assertTrue(step.length() < 0.25, "a first step of " + step.length());
        assertTrue(step.normalize().dotProduct(heading) > 0.98, "it left towards " + step);
    }

    @Test
    void theStarNeverJumpsAndNeverStops() {
        for (double speed : new double[]{0.16, 0.6, 1.1, 1.7}) {
            Supplier<Vec3d> next = cloud(11L);
            Vec3d at = Vec3d.ZERO;
            StarPath path = new StarPath(at, AHEAD, next);
            double flown = 0.0;
            for (int tick = 0; tick < 3000; tick++) {
                Vec3d there = path.advance(speed, next);
                double step = there.distanceTo(at);
                assertTrue(step < speed * 1.35 + 0.05, "a step of " + step + " at a speed of " + speed);
                flown += step;
                at = there;
            }
            assertTrue(flown > 3000 * speed * 0.8, "it only flew " + flown + " blocks at a speed of " + speed);
        }
    }

    private static Supplier<Vec3d> cloud(long seed) {
        Random random = new Random(seed);
        return () -> new Vec3d(random.nextDouble() * 80.0 - 40.0, random.nextDouble() * 21.0 + 3.0, random.nextDouble() * 48.0 - 24.0);
    }
}
