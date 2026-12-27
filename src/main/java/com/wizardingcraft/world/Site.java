package com.wizardingcraft.world;

import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.world.academy.AcademyPlan;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Constructions;
import com.wizardingcraft.world.build.Ground;
import com.wizardingcraft.world.market.WickmarketPlan;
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

import java.util.function.Supplier;

/** Places of the Skerry that can also be raised out of the ground of any other world. */
public enum Site {
    ACADEMY("academy", AcademyPlan::draw, 92, 34, -80, 104, AcademyPlan.ARRIVAL, -8.0F),
    MARKET("market", () -> WickmarketPlan.draw(false), 42, WickmarketPlan.HALF_WIDTH, WickmarketPlan.SEA_END, WickmarketPlan.LAND_END, WickmarketPlan.ARRIVAL, 0.0F);

    private static final int RISING_TICKS = 40;
    private static final int WATCHED_WITHIN = 320;

    private final String key;
    private final Supplier<Blueprint> plan;
    /** How far before the middle the builder stands while it grows. */
    private final int ahead;
    private final int half;
    private final int front;
    private final int back;
    private final BlockPos arrival;
    private final float pitch;

    Site(String key, Supplier<Blueprint> plan, int ahead, int half, int front, int back, BlockPos arrival, float pitch) {
        this.key = key;
        this.plan = plan;
        this.ahead = ahead;
        this.half = half;
        this.front = front;
        this.back = back;
        this.arrival = arrival;
        this.pitch = pitch;
    }

    /** What is said about it, for example while it grows. */
    public Text message(String moment) {
        return Text.translatable("command.wizardingcraft.spawn." + key + moment);
    }

    /** Builds this place ahead of a player, who then finds themself in it. */
    public void raise(ServerPlayerEntity player, Runnable whenDone) {
        ServerWorld world = player.getServerWorld();
        Direction towards = player.getHorizontalFacing();
        BlockRotation turn = Ground.turnTowards(towards);
        BlockPos middle = player.getBlockPos().offset(towards, ahead);
        BlockPos origin = middle.withY(Ground.level(world, middle, turn, half, front, back));
        ServerBossBar progress = new ServerBossBar(message(".progress"), BossBar.Color.BLUE, BossBar.Style.NOTCHED_20);
        progress.setPercent(0.0F);
        world.getPlayers(watcher -> watcher.squaredDistanceTo(player) < WATCHED_WITHIN * WATCHED_WITHIN).forEach(progress::addPlayer);
        Constructions.begin(world, plan.get(), origin, turn, RISING_TICKS, (share, layer) -> {
            progress.setPercent(share);
            settle(world, origin, share, layer);
        }, () -> {
            progress.clearPlayers();
            welcome(player, world, origin, turn);
            whenDone.run();
        });
    }

    /** Stone settles on stone, higher and higher. */
    private void settle(ServerWorld world, BlockPos origin, float share, int layer) {
        if (world.getServer().getTicks() % 2 == 0) {
            Vec3d spot = Vec3d.ofCenter(origin.withY(layer)).add(world.random.nextInt(2 * half) - half, 0.0, world.random.nextInt(2 * half) - half);
            SoundMix.of(SoundEvents.BLOCK_DEEPSLATE_BRICKS_PLACE, 6.0F, 0.5F + 0.6F * share).and(SoundEvents.BLOCK_WOOD_PLACE, 5.0F, 0.6F + 0.6F * share)
                    .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 4.0F, 0.6F + share).playAt(world, spot);
        }
    }

    private void welcome(ServerPlayerEntity player, ServerWorld world, BlockPos origin, BlockRotation turn) {
        Vec3d entrance = Vec3d.ofBottomCenter(arrival.rotate(turn).add(origin));
        SoundMix.of(SoundEvents.BLOCK_BELL_USE, 8.0F, 0.6F).and(SoundEvents.BLOCK_BELL_RESONATE, 6.0F, 1.0F)
                .and(SoundEvents.BLOCK_BEACON_ACTIVATE, 6.0F, 1.0F).playAt(world, entrance);
        if (player.isDisconnected() || player.getServerWorld() != world) {
            return;
        }
        player.stopRiding();
        player.teleport(world, entrance.x, entrance.y, entrance.z, Ground.yaw(0.0F, turn), pitch);
        player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_TELEPORT, SoundCategory.PLAYERS, 0.6F, 0.8F);
    }
}
