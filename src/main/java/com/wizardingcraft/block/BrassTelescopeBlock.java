package com.wizardingcraft.block;

import com.wizardingcraft.network.payload.LookThroughPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.World;

/** Brings far-away things very close to whoever looks through it. */
public class BrassTelescopeBlock extends FacingPropBlock {
    public BrassTelescopeBlock(Settings settings) {
        super(VoxelShapes.union(Block.createCuboidShape(3, 0, 3, 13, 12, 13), Block.createCuboidShape(5, 11, 0, 11, 20, 16)), Support.NONE, settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (player instanceof ServerPlayerEntity viewer) {
            ServerPlayNetworking.send(viewer, new LookThroughPayload(pos));
            world.playSound(null, pos, SoundEvents.ITEM_SPYGLASS_USE, SoundCategory.BLOCKS, 1.0F, 0.8F);
        }
        return ActionResult.success(world.isClient);
    }
}
