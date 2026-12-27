package com.wizardingcraft.client.clockwork;

import com.wizardingcraft.block.entity.ClockworkStairBlockEntity;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.clockwork.ClockworkStairs;
import com.wizardingcraft.clockwork.StairMotion;
import com.wizardingcraft.registry.ModBlocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** The rumbling and the dust of the Clockwork Stair: a warning, clanking wheels while it turns, and a thud when it arrives. */
public final class StairNoise {
    private static final double HEARD_WITHIN = 40.0;
    private static final int WARNING_TICKS = 24;
    private static final int CLANK = 7;
    private static final int DUST = 0xDDD5C4;

    private StairNoise() {
    }

    public static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        if (world == null || client.player == null) {
            return;
        }
        for (ClockworkStairBlockEntity stair : ClockworkStairs.in(world)) {
            if (stair.foot().isInRange(client.player.getPos(), HEARD_WITHIN)) {
                accompany(world, stair, Math.floorMod(world.getTime(), StairMotion.CYCLE_TICKS));
            }
        }
    }

    private static void accompany(ClientWorld world, ClockworkStairBlockEntity stair, int time) {
        Vec3d shaft = stair.foot().add(0.0, StairMotion.RISE, 0.0);
        if (time == StairMotion.STARTS_AT - WARNING_TICKS) {
            play(world, shaft, SoundEvents.BLOCK_CHAIN_BREAK, 1.6F, 0.5F);
            play(world, shaft, SoundEvents.BLOCK_GRINDSTONE_USE, 0.5F, 0.5F);
        }
        for (int flight = 0; flight < StairMotion.FLIGHTS; flight++) {
            int since = time - StairMotion.STARTS_AT - (StairMotion.FLIGHTS - 1 - flight) * StairMotion.LAG_TICKS;
            // The last flight arrives as the next cycle begins.
            if (Math.floorMod(since, StairMotion.CYCLE_TICKS) > StairMotion.SWING_TICKS) {
                continue;
            }
            since = Math.floorMod(since, StairMotion.CYCLE_TICKS);
            Vec3d end = end(stair, flight);
            if (since == 0) {
                play(world, end, SoundEvents.BLOCK_PISTON_EXTEND, 0.9F, 0.5F + 0.06F * flight);
                play(world, end, SoundEvents.BLOCK_IRON_DOOR_OPEN, 0.7F, 0.55F);
                puff(world, end, 5);
            } else if (since == StairMotion.SWING_TICKS) {
                play(world, end, SoundEvents.BLOCK_PISTON_CONTRACT, 1.0F, 0.5F);
                play(world, end, SoundEvents.BLOCK_DEEPSLATE_BRICKS_PLACE, 1.6F, 0.6F);
                play(world, end, SoundEvents.BLOCK_ANVIL_LAND, 0.16F, 0.6F);
                puff(world, end, 12);
            } else if (since % CLANK == 0) {
                // Fastest in the middle of the way.
                float speed = MathHelper.sin(MathHelper.PI * since / StairMotion.SWING_TICKS);
                play(world, end, SoundEvents.BLOCK_CHAIN_STEP, 0.5F + 0.6F * speed, 0.55F + 0.35F * speed);
                play(world, shaft, SoundEvents.BLOCK_COPPER_STEP, 0.4F + 0.4F * speed, 0.6F + 0.3F * speed);
            }
        }
    }

    /** The end of a flight that swings past the gallery. */
    private static Vec3d end(ClockworkStairBlockEntity stair, int flight) {
        double angle = Math.toRadians(stair.bearing(flight, 1.0F));
        double out = StairMotion.OUTER;
        return stair.foot().add(out * Math.sin(angle), StairMotion.floor(flight, out), -out * Math.cos(angle));
    }

    private static void play(ClientWorld world, Vec3d pos, SoundEvent sound, float volume, float pitch) {
        world.playSound(pos.x, pos.y, pos.z, sound, SoundCategory.BLOCKS, volume, pitch * (0.97F + 0.06F * world.random.nextFloat()), false);
    }

    /** Dust runs out from under the steps, and crumbs fall. */
    private static void puff(ClientWorld world, Vec3d end, int amount) {
        Random random = FxStage.random();
        for (int i = FxStage.count(amount); i > 0; i--) {
            Vec3d away = FxStage.randomDirection().multiply(0.05, 0.015, 0.05);
            Look.smoke(DUST).size(0.25, 0.8).alpha(0.42F).life(16, 30).spawn(end.add(away.multiply(14.0)).subtract(0.0, 0.1, 0.0), away);
        }
        BlockStateParticleEffect crumbs = new BlockStateParticleEffect(ParticleTypes.BLOCK, ModBlocks.LIMEWASH_BRICKS.getDefaultState());
        for (int i = 0; i < amount; i++) {
            world.addParticle(crumbs, end.x + random.nextDouble() * 2.0 - 1.0, end.y - 0.3, end.z + random.nextDouble() * 2.0 - 1.0, 0.0, 0.0, 0.0);
        }
    }
}
