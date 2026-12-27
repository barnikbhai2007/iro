package com.wizardingcraft.block;

import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** A block with a lock of its own that Latchlift can turn. */
public interface Latched {
    void lift(ServerPlayerEntity caster, ServerWorld world, BlockPos pos, BlockState state);
}
