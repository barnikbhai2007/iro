package com.wizardingcraft.block;

import com.wizardingcraft.galeball.Matches;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

/** A ship's bell. It rings when somebody pulls the rope or hits it with an arrow. */
public class ShipBellBlock extends FacingPropBlock {
    private static final int BRONZE = 0xE9B44C;
    private static final int PALE_GOLD = 0xFFF3C9;

    public ShipBellBlock(Settings settings) {
        super(Block.createCuboidShape(4, 0, 4, 12, 16, 12), Support.CEILING, settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        ring(world, pos);
        if (player instanceof ServerPlayerEntity ringer) {
            Matches.answerBell(ringer, pos);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    protected void onProjectileHit(World world, BlockState state, BlockHitResult hit, ProjectileEntity projectile) {
        ring(world, hit.getBlockPos());
    }

    private static void ring(World world, BlockPos pos) {
        if (!(world instanceof ServerWorld server)) {
            return;
        }
        server.playSound(null, pos, SoundEvents.BLOCK_BELL_USE, SoundCategory.BLOCKS, 2.0F, 0.75F);
        server.playSound(null, pos, SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.BLOCKS, 0.6F, 1.3F);
        server.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 1.0F, 0.6F);
        server.emitGameEvent(null, GameEvent.BLOCK_ACTIVATE, pos);
        SpellVfx.broadcast(server, SpellVfxPayload.builder(VfxType.SHOCKWAVE, Vec3d.ofCenter(pos).add(0, -0.2, 0))
                .colors(BRONZE, PALE_GOLD).intensity(1.8F).ticks(16).build());
    }
}
