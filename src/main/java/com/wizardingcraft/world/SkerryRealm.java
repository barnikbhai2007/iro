package com.wizardingcraft.world;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.galeball.GaleballField;
import com.wizardingcraft.galeball.GaleballFields;
import com.wizardingcraft.travel.Tidewells;
import com.wizardingcraft.world.academy.AcademyPlan;
import com.wizardingcraft.world.market.WickmarketPlan;
import com.wizardingcraft.world.realm.SkerryBiomeSource;
import com.wizardingcraft.world.realm.SkerryChunkGenerator;
import com.wizardingcraft.world.realm.SkerryPlans;
import com.wizardingcraft.world.realm.SkerryTerrain;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** The island realm that Skerrywick academy stands in. */
public final class SkerryRealm {
    public static final RegistryKey<World> WORLD = RegistryKey.of(RegistryKeys.WORLD, WizardingCraft.id("skerrywick"));
    /** Blocks from the middle of the realm to the edge of the academy's own ground. */
    private static final int GROUNDS_RADIUS = 200;

    /** The highest layer of water. */
    public static final int SEA = 62;
    /** Where the first layer of the academy's rock lies, so that its foot stands a little way out of the water. */
    public static final BlockPos ACADEMY = new BlockPos(0, SEA + 4, 0);
    /** The middle of the market square. Its street ends at the steps of the causeway. */
    public static final BlockPos MARKET = ACADEMY.add(0, 0, -86 - WickmarketPlan.LAND_END);
    /** On an island of its own in the east, with its long side to the academy. */
    public static final GaleballField FIELD = new GaleballField(new BlockPos(134, ACADEMY.getY(), 42), Direction.Axis.Z);
    /** The middle of the forest in the west. */
    public static final BlockPos GNARLWOOD = new BlockPos(-134, ACADEMY.getY(), 52);

    /** Where one can be taken to, and what one looks at there. */
    public enum Place {
        /** On the causeway. */
        ACADEMY("academy", SkerryRealm.ACADEMY.add(AcademyPlan.ARRIVAL), 0.0F),
        /** Just inside the doors of the Lamp Hall. */
        HALL("hall", SkerryRealm.ACADEMY.add(0, AcademyPlan.FLOOR, 3), 0.0F),
        /** On the balcony of the lighthouse. */
        GALLERY("gallery", SkerryRealm.ACADEMY.add(AcademyPlan.GALLERY), 180.0F),
        MARKET("market", SkerryRealm.MARKET.add(WickmarketPlan.ARRIVAL), 0.0F),
        FIELD("field", SkerryRealm.FIELD.center().add(-24, 0, 0), 270.0F),
        GNARLWOOD("gnarlwood", SkerryTerrain.landing(-95, 57), 90.0F);

        private final String key;
        private final BlockPos pos;
        private final float yaw;

        Place(String key, BlockPos pos, float yaw) {
            this.key = key;
            this.pos = pos;
            this.yaw = yaw;
        }

        public String key() {
            return key;
        }

        public Vec3d pos() {
            return Vec3d.ofBottomCenter(pos);
        }

        public float yaw() {
            return yaw;
        }
    }

    private SkerryRealm() {
    }

    public static void registerLifecycle() {
        Registry.register(Registries.BIOME_SOURCE, WizardingCraft.id("skerry"), SkerryBiomeSource.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, WizardingCraft.id("skerry"), SkerryChunkGenerator.CODEC);
        ServerWorldEvents.LOAD.register((server, world) -> {
            if (world.getRegistryKey().equals(WORLD)) {
                SkerryPlans.prepare();
                GaleballFields.get(world).keep(FIELD);
                Tidewells.writeDownSkerry(server);
            }
        });
    }

    /** Whether a place belongs to the academy, where walls are meant to stay where they are. */
    public static boolean isAcademyGround(World world, BlockPos pos) {
        return world.getRegistryKey().equals(WORLD) && Math.max(Math.abs(pos.getX()), Math.abs(pos.getZ())) <= GROUNDS_RADIUS;
    }
}
