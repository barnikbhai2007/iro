package com.wizardingcraft.showcase;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext;

/** Finds the place in front of somebody where something is about to happen. */
final class Stage {
    /** What comes in stops this far in front of a wall. */
    private static final double OFF_THE_WALL = 1.5;
    private static final int SEARCHES_UP = 4;
    private static final int SEARCHES_DOWN = 24;

    private Stage() {
    }

    /**
     * Ground that they can see, or as far as they can see.
     *
     * @param aside degrees to the right of where they look
     */
    static Vec3d before(LivingEntity viewer, double distance, float aside) {
        ServerWorld world = (ServerWorld) viewer.getWorld();
        Vec3d eyes = viewer.getEyePos();
        Vec3d way = Vec3d.fromPolar(0.0F, viewer.getYaw() + aside);
        HitResult hit = world.raycast(new RaycastContext(eyes, eyes.add(way.multiply(distance)), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, viewer));
        double free = hit.getType() == HitResult.Type.MISS ? distance : Math.max(0.0, hit.getPos().distanceTo(eyes) - OFF_THE_WALL);
        return onGround(world, eyes.add(way.multiply(free)));
    }

    /** The nearest floor, first a little above and then below. */
    private static Vec3d onGround(ServerWorld world, Vec3d spot) {
        BlockPos start = BlockPos.ofFloored(spot);
        for (int down = -SEARCHES_UP; down <= SEARCHES_DOWN; down++) {
            BlockPos pos = start.down(down);
            VoxelShape floor = world.getBlockState(pos).getCollisionShape(world, pos);
            if (!floor.isEmpty() && world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()
                    && world.getBlockState(pos.up(2)).getCollisionShape(world, pos.up(2)).isEmpty()) {
                return new Vec3d(spot.x, pos.getY() + floor.getMax(Direction.Axis.Y), spot.z);
            }
        }
        return new Vec3d(spot.x, Math.max(world.getTopY(Heightmap.Type.MOTION_BLOCKING, start.getX(), start.getZ()), world.getBottomY() + 1), spot.z);
    }

    /** Sets something down, looking at whoever it is for. */
    static void place(Entity actor, Vec3d spot, Entity audience) {
        float yaw = (float) Math.toDegrees(Math.atan2(spot.x - audience.getX(), audience.getZ() - spot.z));
        actor.refreshPositionAndAngles(spot.x, spot.y, spot.z, yaw, 0.0F);
        actor.setHeadYaw(yaw);
        actor.setBodyYaw(yaw);
    }
}
