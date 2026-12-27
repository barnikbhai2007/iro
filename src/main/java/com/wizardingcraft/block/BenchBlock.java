package com.wizardingcraft.block;

import com.wizardingcraft.entity.SeatEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;

/** A long bench. Use it to sit down. */
public class BenchBlock extends RunBlock implements Sittable {
    private static final double HEIGHT = 9.0 / 16;

    public BenchBlock(VoxelShape shape, Settings settings) {
        super(shape, settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        return SeatEntity.sit(world, pos, player, HEIGHT);
    }
}
