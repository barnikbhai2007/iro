package com.wizardingcraft.block.entity;

import com.wizardingcraft.block.FacingPropBlock;
import com.wizardingcraft.clockwork.ClockworkStairs;
import com.wizardingcraft.clockwork.StairMotion;
import com.wizardingcraft.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Turns the three flights of a Clockwork Stair and takes everybody along who stands on them. */
public class ClockworkStairBlockEntity extends BlockEntity {
    private static final double REACH = 11.0;
    private static final int RAIL_TICKS = 6;
    private static final double HEIGHT = StairMotion.FLIGHTS * StairMotion.RISE + 3.0;

    private final double[] bearings = new double[StairMotion.FLIGHTS];
    private final double[] turned = new double[StairMotion.FLIGHTS];
    private final boolean[] resting = new boolean[StairMotion.FLIGHTS];
    /** How far the railings of the galleries have let down before each flight, now and a tick ago. */
    private final float[] lowered = new float[StairMotion.FLIGHTS];
    private final float[] lastLowered = new float[StairMotion.FLIGHTS];
    private boolean running;

    public ClockworkStairBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CLOCKWORK_STAIR, pos, state);
    }

    public void tick(World world) {
        for (int flight = 0; flight < StairMotion.FLIGHTS; flight++) {
            double bearing = MathHelper.floorMod(StairMotion.bearing(flight, world.getTime()) + frontBearing(), 360.0);
            turned[flight] = running ? MathHelper.wrapDegrees(bearing - bearings[flight]) : 0.0;
        }
        if (running) {
            carryEveryone(world);
        } else {
            running = true;
            ClockworkStairs.in(world).add(this);
        }
        for (int flight = 0; flight < StairMotion.FLIGHTS; flight++) {
            bearings[flight] = MathHelper.floorMod(StairMotion.bearing(flight, world.getTime()) + frontBearing(), 360.0);
            double swing = StairMotion.swing(flight, world.getTime());
            resting[flight] = swing <= 0.0 || swing >= 1.0;
            lastLowered[flight] = lowered[flight];
            lowered[flight] = MathHelper.stepTowards(lowered[flight], resting[flight] ? 1.0F : 0.0F, 1.0F / RAIL_TICKS);
        }
    }

    /** How far the building's front is turned away from north. */
    private double frontBearing() {
        return getCachedState().get(FacingPropBlock.FACING).asRotation() + 180.0;
    }

    @Override
    public void markRemoved() {
        super.markRemoved();
        if (world != null) {
            ClockworkStairs.in(world).remove(this);
        }
        running = false;
    }

    /** Where a flight points in the world, in degrees from north. */
    public double bearing(int flight, float tickDelta) {
        return bearings[flight] - turned[flight] * (1.0F - tickDelta);
    }

    /** How many degrees a flight has just turned. */
    public double turned(int flight) {
        return turned[flight];
    }

    public boolean isResting(int flight) {
        return resting[flight];
    }

    /**
     * How far a railing is let down in some direction, from 0 to 1, because a flight ends there.
     *
     * @param level  1 and 3 are the galleries, 2 is the landing around the shaft, whose railing turns with the flights
     * @param radius how far from the middle the railing stands
     */
    public float gap(int level, double bearing, double radius, float tickDelta) {
        float gap = 0.0F;
        for (int flight = level - 1; flight <= Math.min(level, StairMotion.FLIGHTS - 1); flight++) {
            double apart = Math.abs(MathHelper.wrapDegrees(bearing - bearing(flight, tickDelta)));
            if (apart < 90.0 && radius * Math.sin(Math.toRadians(apart)) < StairMotion.HALF_WIDTH) {
                gap = Math.max(gap, level % 2 == 0 ? 1.0F : MathHelper.lerp(tickDelta, lastLowered[flight], lowered[flight]));
            }
        }
        return gap;
    }

    /** The middle of the shaft's foot. */
    public Vec3d foot() {
        return Vec3d.ofBottomCenter(pos);
    }

    private Box surroundings() {
        Vec3d foot = foot();
        return new Box(foot.x - REACH, foot.y - 1.0, foot.z - REACH, foot.x + REACH, foot.y + HEIGHT, foot.z + REACH);
    }

    public boolean isNear(Entity entity) {
        return running && surroundings().contains(entity.getPos());
    }

    public Vec3d guide(Vec3d from, Vec3d step, double halfWidth, boolean railed) {
        return StairMotion.guide(bearings, resting, from.subtract(foot()), step, halfWidth, railed);
    }

    public boolean isUnder(Vec3d feet, double slack) {
        return StairMotion.carrier(bearings, feet.subtract(foot()), slack) >= 0;
    }

    public boolean hasFloor(Vec3d feet, double reach) {
        return StairMotion.hasFloor(bearings, feet.subtract(foot()), reach);
    }

    /** Each side moves those it is responsible for: the server creatures and things, a player's game that player. */
    private void carryEveryone(World world) {
        if (turned[0] == 0.0 && turned[1] == 0.0 && turned[2] == 0.0) {
            return;
        }
        Vec3d foot = foot();
        for (Entity entity : world.getOtherEntities(null, surroundings(), entity -> !entity.hasVehicle() && !entity.noClip)) {
            boolean ours = world.isClient ? entity instanceof PlayerEntity player && player.isMainPlayer() : !(entity instanceof PlayerEntity);
            Vec3d feet = entity.getPos().subtract(foot);
            int flight = ours ? StairMotion.carrier(bearings, feet, 0.0) : -1;
            if (flight < 0 || turned[flight] == 0.0) {
                continue;
            }
            double angle = Math.toRadians(turned[flight]);
            double x = feet.x * Math.cos(angle) - feet.z * Math.sin(angle);
            double z = feet.x * Math.sin(angle) + feet.z * Math.cos(angle);
            entity.setPosition(foot.x + x, entity.getY(), foot.z + z);
            entity.setYaw(entity.getYaw() + (float) turned[flight]);
        }
    }
}
