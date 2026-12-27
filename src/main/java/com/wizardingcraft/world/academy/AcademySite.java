package com.wizardingcraft.world.academy;

import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Constructions;
import com.wizardingcraft.world.build.Ground;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Lets an academy rise in front of somebody, anywhere in the world. */
public final class AcademySite {
    private static final int RISING_TICKS = 40;
    /** The builder stands before the steps of the causeway while it grows. */
    private static final int AHEAD = 92;
    private static final int NARROW = 34;
    private static final int WATCHED_WITHIN = 320;

    private final ServerWorld world;
    private final BlockPos origin;
    private final BlockRotation turn;
    private final ServerBossBar progress = new ServerBossBar(Text.translatable("command.wizardingcraft.spawn.academy.progress"),
            BossBar.Color.BLUE, BossBar.Style.NOTCHED_20);

    private AcademySite(ServerWorld world, BlockPos origin, BlockRotation turn) {
        this.world = world;
        this.origin = origin;
        this.turn = turn;
    }

    /** Builds the academy ahead of a player, who then finds themself on its causeway. */
    public static void raise(ServerPlayerEntity player, Runnable whenDone) {
        ServerWorld world = player.getServerWorld();
        Direction towards = player.getHorizontalFacing();
        BlockRotation turn = Ground.turnTowards(towards);
        BlockPos middle = player.getBlockPos().offset(towards, AHEAD);
        int level = Ground.level(world, middle, turn, NARROW, -80, 104);
        AcademySite site = new AcademySite(world, new BlockPos(middle.getX(), level, middle.getZ()), turn);
        Blueprint plan = AcademyPlan.draw();
        site.progress.setPercent(0.0F);
        world.getPlayers(watcher -> watcher.squaredDistanceTo(player) < WATCHED_WITHIN * WATCHED_WITHIN).forEach(site.progress::addPlayer);
        Constructions.begin(world, plan, site.origin, turn, RISING_TICKS, site::grow, () -> {
            site.progress.clearPlayers();
            site.welcome(player);
            whenDone.run();
        });
    }

    private Vec3d at(BlockPos place) {
        return Vec3d.ofBottomCenter(place.rotate(turn).add(origin));
    }

    /** Stone settles on stone, higher and higher. */
    private void grow(float share, int layer) {
        progress.setPercent(share);
        if (world.getServer().getTicks() % 2 == 0) {
            BlockPos spot = new BlockPos(world.random.nextInt(60) - 30, layer - origin.getY(), world.random.nextInt(120) - 60);
            SoundMix.of(SoundEvents.BLOCK_DEEPSLATE_BRICKS_PLACE, 6.0F, 0.5F + 0.6F * share).and(SoundEvents.BLOCK_WOOD_PLACE, 5.0F, 0.6F + 0.6F * share)
                    .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 4.0F, 0.6F + share).playAt(world, at(spot));
        }
    }

    private void welcome(ServerPlayerEntity player) {
        SoundMix.of(SoundEvents.BLOCK_BELL_USE, 8.0F, 0.6F).and(SoundEvents.BLOCK_BELL_RESONATE, 6.0F, 1.0F)
                .and(SoundEvents.BLOCK_BEACON_ACTIVATE, 6.0F, 1.0F).playAt(world, at(new BlockPos(0, AcademyPlan.FLOOR + 8, -30)));
        if (player.isDisconnected() || player.getServerWorld() != world) {
            return;
        }
        Vec3d causeway = at(AcademyPlan.ARRIVAL);
        player.stopRiding();
        player.teleport(world, causeway.x, causeway.y, causeway.z, Ground.yaw(0.0F, turn), -8.0F);
        player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_TELEPORT, SoundCategory.PLAYERS, 0.6F, 0.8F);
    }
}
