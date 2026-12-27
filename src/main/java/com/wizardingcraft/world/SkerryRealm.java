package com.wizardingcraft.world;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** The island realm that Skerrywick academy stands in. */
public final class SkerryRealm {
    public static final RegistryKey<World> WORLD = RegistryKey.of(RegistryKeys.WORLD, WizardingCraft.id("skerrywick"));
    /** Blocks from the middle of the realm to the edge of the academy's own ground. */
    private static final int GROUNDS_RADIUS = 160;

    /** The highest layer of water. */
    public static final int SEA = 62;
    /** Where the first layer of the academy's rock lies, so that its foot stands a little way out of the water. */
    public static final BlockPos ACADEMY = new BlockPos(0, SEA + 4, 0);
    public static final float ARRIVAL_YAW = 0.0F;
    /** On the quay before the causeway, with the market on both sides and the academy ahead. */
    private static final BlockPos ARRIVAL = ACADEMY.add(0, 0, -116);

    private SkerryRealm() {
    }

    /** Where everybody comes ashore. */
    public static Vec3d arrival() {
        return Vec3d.ofBottomCenter(ARRIVAL);
    }

    /** Whether a place belongs to the academy, where walls are meant to stay where they are. */
    public static boolean isAcademyGround(World world, BlockPos pos) {
        return world.getRegistryKey().equals(WORLD) && Math.max(Math.abs(pos.getX()), Math.abs(pos.getZ())) <= GROUNDS_RADIUS;
    }
}
