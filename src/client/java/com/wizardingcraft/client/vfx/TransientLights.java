package com.wizardingcraft.client.vfx;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LightBlock;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Real light for brief flashes, made by placing invisible light blocks in this client's copy of the
 * world. The server never sees them, and because the light is ordinary block light it works with
 * Sodium and with shader packs.
 */
public final class TransientLights {
    /** Each change relights a chunk section, so the number at once is kept small. */
    private static final int MAX_LIGHTS = 16;
    private static final int BRIGHTEST = 15;
    private static final int UPDATE_FLAGS = Block.NOTIFY_ALL | Block.FORCE_STATE;
    private static final int FADE_STEP_TICKS = 2;

    private static final List<Light> LIGHTS = new ArrayList<>();

    private TransientLights() {
    }

    /** @param strength 0 to 1 */
    public static void start(ClientWorld world, Vec3d spot, float strength, int durationTicks) {
        int level = MathHelper.clamp(Math.round(strength * BRIGHTEST), 1, BRIGHTEST);
        BlockPos pos = BlockPos.ofFloored(spot);
        for (Light light : LIGHTS) {
            if (light.world == world && light.pos.equals(pos)) {
                light.restart(Math.max(level, light.shownLevel), durationTicks);
                return;
            }
        }
        BlockState replaced = world.getBlockState(pos);
        if (LIGHTS.size() < MAX_LIGHTS && replaced.isAir()) {
            Light light = new Light(world, pos, replaced);
            light.restart(level, durationTicks);
            LIGHTS.add(light);
        }
    }

    public static void tick(ClientWorld world) {
        LIGHTS.removeIf(light -> light.world != world || light.tick());
    }

    public static void reset() {
        LIGHTS.clear();
    }

    private static final class Light {
        private final ClientWorld world;
        private final BlockPos pos;
        private final BlockState replaced;
        private int peakLevel;
        private int shownLevel;
        private int age;
        private int duration;

        private Light(ClientWorld world, BlockPos pos, BlockState replaced) {
            this.world = world;
            this.pos = pos;
            this.replaced = replaced;
        }

        private void restart(int level, int durationTicks) {
            peakLevel = level;
            age = 0;
            duration = durationTicks;
            show(level);
        }

        /** Returns true once the light is finished and the block has been put back. */
        private boolean tick() {
            if (!world.getBlockState(pos).equals(stateFor(shownLevel))) {
                // The server changed this block in the meantime. Its version wins.
                return true;
            }
            age++;
            if (age >= duration) {
                world.setBlockState(pos, replaced, UPDATE_FLAGS);
                return true;
            }
            if (age % FADE_STEP_TICKS == 0) {
                show(Math.max(1, MathHelper.ceil(peakLevel * (1.0F - (float) age / duration))));
            }
            return false;
        }

        private void show(int level) {
            if (level != shownLevel) {
                shownLevel = level;
                world.setBlockState(pos, stateFor(level), UPDATE_FLAGS);
            }
        }

        private static BlockState stateFor(int level) {
            return Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, level);
        }
    }
}
