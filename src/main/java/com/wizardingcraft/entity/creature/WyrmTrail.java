package com.wizardingcraft.entity.creature;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a serpent's head has been. The rest of its body goes the same way, piece by piece. Server and
 * client each keep one of these, so nothing but the head has to be sent.
 */
public final class WyrmTrail {
    /** Blocks between two remembered places. */
    private static final double STEP = 0.2;
    /** How quickly bends that are too tight for a body straighten themselves, per tick. */
    private static final double EASE = 0.12;
    /** So many blocks behind the head come round with it when it turns without going anywhere. */
    private static final double NECK = 6.0;

    private final double length;
    /** From the newest to the oldest, without the head itself. */
    private final List<Vec3d> places = new ArrayList<>();
    private Vec3d head;

    /** @param length blocks from the head to the end of the tail */
    public WyrmTrail(double length) {
        this.length = length;
    }

    /** Lays the whole body out in a straight line behind the head. */
    public void stretch(Vec3d head, Vec3d behind) {
        this.head = head;
        places.clear();
        for (double along = STEP; along < length + STEP; along += STEP) {
            places.add(head.add(behind.multiply(along)));
        }
    }

    public boolean isEmpty() {
        return head == null;
    }

    /** The head has moved. */
    public void follow(Vec3d newHead) {
        if (isEmpty()) {
            stretch(newHead, new Vec3d(0.0, 0.0, 1.0));
            return;
        }
        Vec3d newest = places.isEmpty() ? head : places.getFirst();
        double gone = newest.distanceTo(newHead);
        if (gone > length) {
            // It has not crawled there.
            Vec3d back = newest.subtract(newHead).normalize();
            stretch(newHead, back);
            return;
        }
        head = newHead;
        for (double along = STEP; along <= gone; along += STEP) {
            places.addFirst(newest.lerp(newHead, along / gone));
        }
        ease();
        forget();
    }

    /**
     * The head has turned on the spot. The neck swings round behind it, and the tail stays where it is.
     *
     * @param yaw how far, in degrees
     */
    public void turn(float yaw, Ground surface) {
        double along = 0.0;
        Vec3d last = head;
        for (int i = 0; i < places.size(); i++) {
            Vec3d place = places.get(i);
            along += last.distanceTo(place);
            last = place;
            if (along >= NECK) {
                break;
            }
            float share = (float) (1.0 - along / NECK);
            Vec3d swung = head.add(place.subtract(head).rotateY(-yaw * MathHelper.RADIANS_PER_DEGREE * share * share * (3.0F - 2.0F * share)));
            places.set(i, new Vec3d(swung.x, surface.below(swung), swung.z));
        }
        forget();
    }

    private void ease() {
        for (int i = 1; i < places.size() - 1; i++) {
            Vec3d between = places.get(i - 1).lerp(places.get(i + 1), 0.5);
            places.set(i, places.get(i).lerp(between, EASE));
        }
    }

    private void forget() {
        double along = 0.0;
        Vec3d last = head;
        for (int i = 0; i < places.size(); i++) {
            along += last.distanceTo(places.get(i));
            last = places.get(i);
            if (along > length + STEP) {
                places.subList(i + 1, places.size()).clear();
                return;
            }
        }
    }

    /** Lets everything that hangs in the air sink, down to the height of the ground below it. */
    public void settle(double fall, Ground ground) {
        for (int i = 0; i < places.size(); i++) {
            Vec3d place = places.get(i);
            double floor = ground.below(place);
            if (place.y > floor) {
                places.set(i, new Vec3d(place.x, Math.max(floor, place.y - fall), place.z));
            }
        }
    }

    /** How high the ground is at a place, or the height of the place itself if it is to stay as it is. */
    @FunctionalInterface
    public interface Ground {
        double below(Vec3d place);
    }

    /**
     * Where the pieces of the body are.
     *
     * @param first blocks from the head to the first piece
     * @param apart blocks between two pieces
     */
    public Vec3d[] pieces(int count, double first, double apart) {
        Vec3d[] pieces = new Vec3d[count];
        double wanted = first;
        double along = 0.0;
        Vec3d last = head;
        int next = 0;
        for (int i = 0; i < places.size() && next < count; i++) {
            Vec3d place = places.get(i);
            double step = last.distanceTo(place);
            while (next < count && along + step >= wanted) {
                double share = step < 1.0E-6 ? 0.0 : MathHelper.clamp((wanted - along) / step, 0.0, 1.0);
                pieces[next++] = last.lerp(place, share);
                wanted += apart;
            }
            along += step;
            last = place;
        }
        while (next < count) {
            pieces[next++] = last;
        }
        return pieces;
    }
}
