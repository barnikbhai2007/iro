package com.wizardingcraft.block;

import com.wizardingcraft.house.HouseStandings;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Whoever stands at it can read out how many points each House has. */
public class CormorantLecternBlock extends FacingPropBlock {
    public CormorantLecternBlock(Settings settings) {
        super(Block.createCuboidShape(2, 0, 2, 14, 19, 14), Support.NONE, settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world instanceof ServerWorld server) {
            HouseStandings.readOut(server, pos);
        }
        return ActionResult.success(world.isClient);
    }
}
