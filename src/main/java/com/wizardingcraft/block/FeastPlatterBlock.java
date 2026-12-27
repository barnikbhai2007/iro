package com.wizardingcraft.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

/** A platter from the Lamp Hall. Use it to eat a helping. It fills itself again. */
public class FeastPlatterBlock extends FacingPropBlock {
    private static final int FOOD = 6;
    private static final float SATURATION = 0.6F;

    public FeastPlatterBlock(Settings settings) {
        super(Block.createCuboidShape(1, 0, 3, 15, 4, 13), Support.NONE, settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.canConsume(false)) {
            return ActionResult.PASS;
        }
        if (world instanceof ServerWorld server) {
            player.getHungerManager().add(FOOD, SATURATION);
            server.playSound(null, pos, SoundEvents.ENTITY_GENERIC_EAT, SoundCategory.PLAYERS, 0.6F, 0.9F + server.random.nextFloat() * 0.2F);
            server.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.7F, 1.5F);
            server.spawnParticles(ParticleTypes.WAX_OFF, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 6, 0.25, 0.05, 0.2, 0.4);
            server.emitGameEvent(player, GameEvent.EAT, pos);
        }
        return ActionResult.success(world.isClient);
    }
}
