package com.wizardingcraft.broom;

import com.wizardingcraft.spell.SoundMix;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/** The way of a called broom to whoever called it. It waits beside them, or catches them if they are falling. */
final class BroomErrand {
    private static final int MOST_TICKS = 400;
    private static final double ARRIVED = 0.3;
    private static final double CAUGHT = 1.9;
    private static final double WAITS_AHEAD = 1.7;
    /** Blocks per tick that somebody has to drop by before the broom hurries to catch them. */
    private static final double FALLING = -0.05;
    private static final double AIR_BELOW = 3.0;
    private static final double CATCH_SPEED = 3.2;
    /** This close it turns its side to the caller, ready to be mounted. */
    private static final double TURNS_AT = 3.5;
    private static final double CLEARANCE = 2.0;

    private static final SoundMix ARRIVE = SoundMix.of(SoundEvents.ENTITY_PHANTOM_FLAP, 0.8F, 1.3F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.9F, 1.2F)
            .and(SoundEvents.BLOCK_BAMBOO_WOOD_HIT, 0.5F, 1.2F);
    private static final SoundMix CATCH = SoundMix.of(SoundEvents.ENTITY_PHANTOM_SWOOP, 1.0F, 1.3F)
            .and(SoundEvents.ITEM_TRIDENT_RIPTIDE_1.value(), 0.5F, 1.5F);

    private final BroomEntity broom;
    private final ServerPlayerEntity caller;
    /** From the caller to where it means to wait. */
    private final Vec3d ahead;
    private Vec3d callerWas;
    private int ticks;

    BroomErrand(BroomEntity broom, ServerPlayerEntity caller) {
        this.broom = broom;
        this.caller = caller;
        this.ahead = Vec3d.fromPolar(0.0F, caller.getYaw() + 12.0F).multiply(WAITS_AHEAD);
        this.callerWas = caller.getPos();
    }

    /**
     * Flies on for one tick.
     *
     * @return whether it is still on its way
     */
    boolean steer() {
        if (!caller.isAlive() || caller.isRemoved() || caller.hasVehicle() || caller.getWorld() != broom.getWorld() || ++ticks > MOST_TICKS) {
            return false;
        }
        Vec3d moved = caller.getPos().subtract(callerWas);
        callerWas = caller.getPos();
        boolean catches = moved.y < FALLING && isHighUp();
        Vec3d goal = catches ? caller.getPos().add(moved.multiply(2.0)).add(0.0, -0.4, 0.0) : waitingSpot();
        Vec3d way = goal.subtract(broom.getPos());
        double distance = way.length();
        if (catches && distance < CAUGHT) {
            broom.setYaw(caller.getYaw());
            broom.setVelocity(new Vec3d(moved.x, moved.y * 0.5, moved.z));
            broom.carry(caller);
            CATCH.playOn(broom);
            return true;
        }
        if (!catches && distance < ARRIVED) {
            broom.setPosition(goal);
            broom.setVelocity(Vec3d.ZERO);
            ARRIVE.playOn(broom);
            return false;
        }
        double fastest = catches ? CATCH_SPEED : Math.max(1.2, broom.kind().topStep() * 1.2);
        double speed = Math.min(fastest, 0.05 + distance * (catches ? 0.5 : 0.15));
        Vec3d wanted = way.multiply(speed / Math.max(distance, 1.0E-4));
        broom.setVelocity(broom.getVelocity().lerp(catches ? wanted : overObstacles(wanted, way.horizontalLength()), catches ? 0.5 : 0.26));
        face(way.horizontalLength());
        return true;
    }

    private boolean isHighUp() {
        Box below = caller.getBoundingBox().stretch(0.0, -AIR_BELOW, 0.0);
        return !caller.isOnGround() && !caller.isTouchingWater() && !caller.getAbilities().flying && caller.getWorld().isSpaceEmpty(caller, below);
    }

    /** In front of the caller if there is room, and otherwise beside or behind them. */
    private Vec3d waitingSpot() {
        Vec3d feet = caller.getPos();
        for (int quarter = 0; quarter < 4; quarter++) {
            Vec3d spot = feet.add(ahead.rotateY(quarter * MathHelper.HALF_PI));
            if (broom.getWorld().isSpaceEmpty(broom, broom.getDimensions(broom.getPose()).getBoxAt(spot))) {
                return spot;
            }
        }
        return feet;
    }

    /** Out in the open it flies over trees and houses rather than through them. */
    private Vec3d overObstacles(Vec3d wanted, double distance) {
        World world = broom.getWorld();
        if (distance < 5.0 || !world.isSkyVisible(BlockPos.ofFloored(caller.getEyePos()))) {
            return wanted;
        }
        Vec3d soon = broom.getPos().add(wanted.multiply(5.0));
        int top = Math.max(world.getTopY(Heightmap.Type.MOTION_BLOCKING, MathHelper.floor(broom.getX()), MathHelper.floor(broom.getZ())),
                world.getTopY(Heightmap.Type.MOTION_BLOCKING, MathHelper.floor(soon.x), MathHelper.floor(soon.z)));
        return broom.getY() > top + CLEARANCE ? wanted : new Vec3d(wanted.x * 0.5, Math.max(wanted.y, 0.6), wanted.z * 0.5);
    }

    private void face(double distance) {
        Vec3d velocity = broom.getVelocity();
        boolean near = distance < TURNS_AT;
        float yaw = near ? caller.getYaw() + 90.0F : (float) (MathHelper.atan2(velocity.z, velocity.x) * MathHelper.DEGREES_PER_RADIAN) - 90.0F;
        float pitch = near ? 0.0F : (float) (-MathHelper.atan2(velocity.y, velocity.horizontalLength()) * MathHelper.DEGREES_PER_RADIAN);
        broom.setYaw(broom.getYaw() + MathHelper.wrapDegrees(yaw - broom.getYaw()) * 0.22F);
        broom.setPitch(MathHelper.lerp(0.25F, broom.getPitch(), pitch));
    }
}
