package com.wizardingcraft.block;

import com.wizardingcraft.sorting.SortingService;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** The old storm lamp that finds out which House somebody belongs to. It can also be worn as a hat. */
public class KindlingLanternBlock extends FacingPropBlock {
    private static final double FLAME = 0.4;

    public KindlingLanternBlock(Settings settings) {
        super(Block.createCuboidShape(1, 0, 1, 15, 15, 15), Support.NONE, settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (player instanceof ServerPlayerEntity student) {
            SortingService.beginCeremony(student, Vec3d.ofBottomCenter(pos).add(0.0, FLAME, 0.0));
        }
        return ActionResult.success(world.isClient);
    }
}
