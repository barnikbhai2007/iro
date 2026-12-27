package com.wizardingcraft.world;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** The island realm that Skerrywick academy stands in. */
public final class SkerryRealm {
    public static final RegistryKey<World> WORLD = RegistryKey.of(RegistryKeys.WORLD, WizardingCraft.id("skerrywick"));
    /** Blocks from the middle of the realm to the edge of the academy's own ground. */
    private static final int GROUNDS_RADIUS = 160;

    private SkerryRealm() {
    }

    /** Whether a place belongs to the academy, where walls are meant to stay where they are. */
    public static boolean isAcademyGround(World world, BlockPos pos) {
        return world.getRegistryKey().equals(WORLD) && Math.max(Math.abs(pos.getX()), Math.abs(pos.getZ())) <= GROUNDS_RADIUS;
    }
}
