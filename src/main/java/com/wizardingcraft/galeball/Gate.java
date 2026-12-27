package com.wizardingcraft.galeball;

import net.minecraft.util.math.Vec3d;

/**
 * One gate on one mast.
 *
 * @param end which mast it is on: -1 or 1
 */
public record Gate(GaleballField field, int end, GateKind kind) {
    private static final double DIAGONAL = Math.sqrt(0.5);

    /** Blocks between the turf and the block a gate stands on. */
    public static int footOf(GateKind kind) {
        int foot = 8;
        for (GateKind below : GateKind.values()) {
            if (below == kind) {
                break;
            }
            // A piece of the mast stands between two gates.
            foot += below.height() + 1;
        }
        return foot;
    }

    /** The middle of the opening. */
    public Vec3d middle() {
        return field.at(end * GaleballField.MAST, footOf(kind) + kind.centerHeight(), 0.0);
    }

    /** Away from the middle of the field. */
    public Vec3d outwards() {
        return field.way(end, 0.0, 0.0);
    }

    /** Whether something that moved from one point to another in a straight line went through the opening, either way. */
    public boolean crossedBy(Vec3d from, Vec3d to) {
        Vec3d middle = middle();
        Vec3d normal = outwards();
        double before = from.subtract(middle).dotProduct(normal);
        double after = to.subtract(middle).dotProduct(normal);
        if (before < 0.0 == after < 0.0) {
            return false;
        }
        Vec3d at = from.lerp(to, before / (before - after)).subtract(middle);
        return isInside(at.y, at.dotProduct(field.way(0.0, 0.0, 1.0)));
    }

    /** The opening has eight sides of the same length, with a flat one at the bottom. */
    private boolean isInside(double up, double aside) {
        double high = Math.abs(up);
        double wide = Math.abs(aside);
        return Math.max(Math.max(high, wide), (high + wide) * DIAGONAL) <= kind.radius();
    }
}
