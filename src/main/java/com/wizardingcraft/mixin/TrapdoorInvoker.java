package com.wizardingcraft.mixin;

import net.minecraft.block.TrapdoorBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Plays the sound a trapdoor of this material makes. */
@Mixin(TrapdoorBlock.class)
public interface TrapdoorInvoker {
    @Invoker("playToggleSound")
    void wizardingcraft$playToggleSound(@Nullable PlayerEntity player, World world, BlockPos pos, boolean open);
}
