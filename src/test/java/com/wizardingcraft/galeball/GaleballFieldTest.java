package com.wizardingcraft.galeball;

import com.mojang.serialization.JsonOps;
import com.wizardingcraft.house.House;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The geometry of the field and its gates, for fields that lie either way. */
class GaleballFieldTest {
    private static final List<GaleballField> FIELDS = List.of(
            new GaleballField(new BlockPos(100, 64, -40), Direction.Axis.X),
            new GaleballField(new BlockPos(-7, 70, 12), Direction.Axis.Z));

    private static void assertClose(Vec3d expected, Vec3d actual) {
        assertTrue(expected.distanceTo(actual) < 1.0E-6, "expected " + expected + " but it was " + actual);
    }

    @Test
    void aPlaceOnTheFieldIsFoundAgain() {
        for (GaleballField field : FIELDS) {
            for (Vec3d place : List.of(Vec3d.ZERO, new Vec3d(42.0, 13.5, 0.0), new Vec3d(-17.25, 3.0, 20.0), new Vec3d(5.0, 30.0, -27.0))) {
                assertClose(place, field.locate(field.at(place.x, place.y, place.z)));
            }
        }
    }

    @Test
    void blocksLieWhereTheDrawingHasThem() {
        for (GaleballField field : FIELDS) {
            BlockPos drawn = new BlockPos(-19, 8, 34);
            assertEquals(field.block(-19, 8, 34), field.place(drawn));
            assertClose(Vec3d.ofBottomCenter(field.block(-19, 8, 34)), field.at(-19.0, 8.0, 34.0));
            assertClose(field.at(11.0, 2.0, -3.0), field.at(10.0, 1.0, -5.0).add(field.way(1.0, 1.0, 2.0)));
        }
    }

    @Test
    void itIsRememberedAsItIs() {
        for (GaleballField field : FIELDS) {
            var saved = GaleballField.CODEC.encodeStart(JsonOps.INSTANCE, field).getOrThrow();
            assertEquals(field, GaleballField.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
        }
    }

    @Test
    void theBellsHangInTheGateways() {
        for (GaleballField field : FIELDS) {
            assertTrue(field.isBell(field.block(0, GaleballField.BELL_HEIGHT, GaleballField.GATEWAY)));
            assertTrue(field.isBell(field.block(0, GaleballField.BELL_HEIGHT, -GaleballField.GATEWAY)));
            assertFalse(field.isBell(field.block(0, GaleballField.BELL_HEIGHT, 0)));
            assertFalse(field.isBell(field.block(GaleballField.GATEWAY, GaleballField.BELL_HEIGHT, 0)));
        }
    }

    @Test
    void theWindBringsBackWhateverLeaves() {
        for (GaleballField field : FIELDS) {
            Vec3d at = field.at(0.0, 10.0, 26.0);
            Vec3d speed = field.way(0.2, 0.3, 1.4);
            for (int tick = 0; tick < 200; tick++) {
                speed = field.keepInside(at, speed);
                at = at.add(speed);
                assertTrue(field.outwards(at) < 1.6, "it got away to " + field.locate(at));
            }
            assertTrue(field.contains(at), "it should be back, but it is at " + field.locate(at));
        }
    }

    @Test
    void everyHouseHasAStandOfItsOwn() {
        for (GaleballField field : FIELDS) {
            for (House one : House.values()) {
                Vec3d seat = field.inStand(one, 0.0, GaleballField.FIRST_BENCH_HEIGHT, GaleballField.FIRST_BENCH_BACK);
                assertTrue(field.outwards(seat) > 1.1, "nobody should sit on the field");
                assertTrue(field.surroundings().contains(seat), "the stands are part of it");
                for (House other : House.values()) {
                    double apart = seat.distanceTo(field.inStand(other, 0.0, GaleballField.FIRST_BENCH_HEIGHT, GaleballField.FIRST_BENCH_BACK));
                    assertTrue(one == other || apart > 2 * GaleballField.BENCH_TO + 4, one + " and " + other + " sit on each other");
                }
            }
        }
    }

    @Test
    void goingThroughAGateCountsEitherWay() {
        for (GaleballField field : FIELDS) {
            assertEquals(6, field.gates().size());
            for (Gate gate : field.gates()) {
                Vec3d before = gate.middle().subtract(gate.outwards().multiply(1.5)).add(0.0, 0.4, 0.0);
                Vec3d behind = gate.middle().add(gate.outwards().multiply(0.7));
                assertTrue(gate.crossedBy(before, behind));
                assertTrue(gate.crossedBy(behind, before));
                assertFalse(gate.crossedBy(before, before.add(field.way(0.0, 1.0, 1.0))), "it stayed on one side");
                assertFalse(gate.crossedBy(before.add(0.0, 6.0, 0.0), behind.add(0.0, 6.0, 0.0)), "it went over the gate");
            }
        }
    }

    @Test
    void onlyTheEightSidedOpeningCounts() {
        for (GaleballField field : FIELDS) {
            for (Gate gate : field.gates()) {
                double radius = gate.kind().radius();
                assertTrue(isThrough(gate, 0.0, radius - 0.01));
                assertFalse(isThrough(gate, 0.0, radius + 0.01));
                assertTrue(isThrough(gate, -radius + 0.01, 0.0));
                assertFalse(isThrough(gate, -radius - 0.01, 0.0));
                assertTrue(isThrough(gate, 0.7 * radius, -0.7 * radius));
                assertFalse(isThrough(gate, 0.9 * radius, 0.9 * radius), "that is the corner that an octagon does not have");
            }
        }
    }

    private static boolean isThrough(Gate gate, double up, double aside) {
        Vec3d at = gate.middle().add(gate.field().way(0.0, up, aside));
        return gate.crossedBy(at.subtract(gate.outwards()), at.add(gate.outwards()));
    }

    @Test
    void smallerGatesStandHigherAndAreWorthMore() {
        List<Gate> gates = FIELDS.getFirst().gates(1);
        assertEquals(List.of(5, 10, 20), gates.stream().map(gate -> gate.kind().points()).toList());
        for (int i = 1; i < gates.size(); i++) {
            Gate below = gates.get(i - 1);
            Gate above = gates.get(i);
            assertTrue(above.kind().radius() < below.kind().radius());
            double top = below.middle().y + below.kind().radius() + GateKind.RING;
            assertTrue(above.middle().y - above.kind().radius() - GateKind.RING >= top, "the gates touch each other");
        }
        assertTrue(gates.getLast().middle().y < FIELDS.getFirst().center().getY() + GaleballField.CEILING - 3.0, "the crown gate has to be within reach");
    }
}
