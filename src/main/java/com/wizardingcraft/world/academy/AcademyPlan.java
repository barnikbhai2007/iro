package com.wizardingcraft.world.academy;

import com.wizardingcraft.world.build.Blueprint;
import net.minecraft.util.math.BlockPos;

/**
 * Skerrywick academy on its rock: a causeway, a court, the Lamp Hall and behind it the great lighthouse with the
 * Clockwork Stair, around which the House rooms, the observatory and an old ship are gathered. The front looks north.
 */
public final class AcademyPlan {
    /** The first layer above the academy's paving. Below it are six layers of rock. */
    public static final int FLOOR = 6;
    /** How far the middle of the lighthouse lies behind the front of the hall. */
    static final int TOWER = 57;

    /** The works of the Clockwork Stair, in the middle of the lighthouse. */
    public static final BlockPos STAIR = new BlockPos(0, FLOOR, TOWER);
    /** On the causeway, with everything in view. */
    public static final BlockPos ARRIVAL = new BlockPos(0, FLOOR, -62);
    /** Before the pedestal with the Kindling Lantern. */
    public static final BlockPos DAIS = new BlockPos(0, FLOOR + 2, 36);
    /** On the balcony of the lighthouse. */
    public static final BlockPos GALLERY = new BlockPos(0, LighthousePlan.GALLERY, TOWER - 13);

    /** From the plan's middle to its farthest corner. */
    public static final int REACH = 112;

    private AcademyPlan() {
    }

    public static Blueprint draw() {
        Blueprint plan = new Blueprint();
        clear(plan);
        RockPlan.draw(plan);
        CausewayPlan.draw(plan);
        LampHallPlan.draw(plan);
        LighthousePlan.draw(plan);
        CellarsPlan.draw(plan);
        KilnPlan.draw(plan);
        GlasshousePlan.draw(plan);
        ObservatoryPlan.draw(plan);
        DuellingDeckPlan.draw(plan);
        return plan;
    }

    /** Makes room where the academy goes, and leaves the land around it alone. */
    private static void clear(Blueprint plan) {
        plan.clear(-6, 0, -86, 6, 24, -27)
                .clear(-24, 0, -30, 24, 34, -4)
                .clear(-19, 0, -4, 19, 40, 46)
                .clear(-19, 0, 40, 19, 78, 76)
                .clear(-44, 0, 44, -14, 44, 71)
                .clear(16, 0, -6, 36, 36, 47)
                .clear(14, 0, 45, 45, 48, 70)
                .clear(-16, 0, 72, 16, 26, 106);
    }
}
