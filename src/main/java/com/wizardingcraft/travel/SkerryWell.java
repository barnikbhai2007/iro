package com.wizardingcraft.travel;

import com.wizardingcraft.world.SkerryRealm;
import com.wizardingcraft.world.academy.CellarsPlan;
import com.wizardingcraft.world.academy.GlasshousePlan;
import com.wizardingcraft.world.academy.KilnPlan;
import com.wizardingcraft.world.academy.LampHallPlan;
import com.wizardingcraft.world.academy.LighthousePlan;
import com.wizardingcraft.world.academy.ObservatoryPlan;
import com.wizardingcraft.world.market.WickmarketPlan;
import com.wizardingcraft.world.realm.WildsPlan;
import net.minecraft.util.math.BlockPos;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

/** The basins of the Skerry. They know each other: whoever has used one of them has all of them on the chart. */
public enum SkerryWell {
    LAMP_HALL("lamp_hall", SkerryRealm.ACADEMY.add(LampHallPlan.WELL), 2, 1, 0.0F),
    STILLROOM("stillroom", SkerryRealm.ACADEMY.add(KilnPlan.STILLROOM_WELL), -1, 2, 90.0F),
    LANTERN_GALLERY("lantern_gallery", SkerryRealm.ACADEMY.add(LighthousePlan.WELL), 1, -1, 180.0F),
    KILN_LOFT("kiln_loft", SkerryRealm.ACADEMY.add(KilnPlan.LOFT_WELL), 1, 0, 270.0F),
    GLASSHOUSE("glasshouse", SkerryRealm.ACADEMY.add(GlasshousePlan.WELL), 0, 1, 0.0F),
    OBSERVATORY("observatory", SkerryRealm.ACADEMY.add(ObservatoryPlan.WELL), 1, 0, 270.0F),
    CELLARS("cellars", SkerryRealm.ACADEMY.add(CellarsPlan.WELL), 0, 1, 0.0F),
    WICKMARKET("wickmarket", SkerryRealm.MARKET.add(WickmarketPlan.WELL), 1, 1, 0.0F),
    FIELD("field", SkerryRealm.FIELD.center().add(WildsPlan.FIELD_WELL), 1, 0, 270.0F),
    GNARLWOOD("gnarlwood", WildsPlan.gnarlwoodWell(), 0, 1, 90.0F);

    private final String key;
    private final BlockPos pool;
    private final BlockPos arrival;
    private final float facing;

    /** @param x how far beside the basin one arrives */
    SkerryWell(String key, BlockPos pool, int x, int z, float facing) {
        this.key = key;
        this.pool = pool;
        this.arrival = pool.add(x, 0, z);
        this.facing = facing;
    }

    /** The same in every world. */
    public UUID id() {
        return UUID.nameUUIDFromBytes(("wizardingcraft:" + key).getBytes(StandardCharsets.UTF_8));
    }

    public BlockPos pool() {
        return pool;
    }

    public BlockPos arrival() {
        return arrival;
    }

    public Tidewell entry() {
        return new Tidewell(id(), Tidewell.PLACE + key, SkerryRealm.WORLD, pool, arrival, facing);
    }

    public static boolean isOne(UUID id) {
        return Arrays.stream(values()).anyMatch(well -> well.id().equals(id));
    }
}
