package com.wizardingcraft.light;

import com.wizardingcraft.block.DousedLightBlock;
import com.wizardingcraft.block.entity.DousedLightBlockEntity;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.Fluids;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Puts lamps out without breaking them, and lets them burn again. */
public final class Lamps {
    /** Nothing beside it has to know: a dark torch still hangs where the torch was. */
    private static final int QUIETLY = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    private Lamps() {
    }

    public static boolean burns(BlockState state) {
        return state.isIn(ModTags.LAMPS) && (!state.contains(Properties.LIT) || state.get(Properties.LIT));
    }

    /** Whether this is a lamp that has been put out. */
    public static boolean isOut(BlockState state) {
        return state.getBlock() instanceof DousedLightBlock || state.isIn(ModTags.LAMPS) && state.contains(Properties.LIT) && !state.get(Properties.LIT);
    }

    /** Lamps that know how to be dark simply go dark. All others are replaced by something that remembers what they were. */
    public static boolean putOut(World world, BlockPos pos) {
        BlockState lamp = world.getBlockState(pos);
        if (!burns(lamp)) {
            return false;
        }
        if (lamp.contains(Properties.LIT)) {
            world.setBlockState(pos, lamp.with(Properties.LIT, false));
            return true;
        }
        world.setBlockState(pos, ModBlocks.DOUSED_LIGHT.getDefaultState().with(DousedLightBlock.WATERLOGGED, lamp.getFluidState().isOf(Fluids.WATER)), QUIETLY);
        if (world.getBlockEntity(pos) instanceof DousedLightBlockEntity dark) {
            dark.remember(lamp);
        }
        return true;
    }

    public static boolean rekindle(World world, BlockPos pos) {
        BlockState dark = world.getBlockState(pos);
        if (!isOut(dark)) {
            return false;
        }
        if (dark.getBlock() instanceof DousedLightBlock) {
            world.setBlockState(pos, DousedLightBlock.lampAt(world, pos), QUIETLY);
        } else {
            world.setBlockState(pos, dark.with(Properties.LIT, true));
        }
        return true;
    }

    /** Where its flame is, more or less. */
    public static Vec3d flameOf(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getOutlineShape(world, pos).isEmpty() ? pos.toCenterPos() : state.getOutlineShape(world, pos).getBoundingBox().getCenter().add(Vec3d.of(pos));
    }
}
