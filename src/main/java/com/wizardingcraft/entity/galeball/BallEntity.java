package com.wizardingcraft.entity.galeball;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * A ball that moves by itself. Between two reports from the server every client carries it on the way it was going,
 * so that it glides, and is where players see it.
 */
public abstract class BallEntity extends Entity {
    /** How much of the difference to the server's report is made up for in each tick. */
    private static final double CATCH_UP = 0.35;
    private static final double JUMP = 10.0;
    /** Degrees that a ball rolls on for every block it flies. */
    private static final double ROLL = 34.0;
    private static final double SLOWEST_ROLL = 1.2;

    private int match;
    private @Nullable Vec3d reported;
    private float reportedYaw;
    private float reportedPitch;

    /** How far it has rolled and which way it rolls, in degrees. Kept only by the client, which draws it. */
    private float rolled;
    private float previouslyRolled;
    private float rollsTowards;

    protected BallEntity(EntityType<? extends BallEntity> type, World world) {
        super(type, world);
    }

    /** Moves the ball for one tick on the server. */
    protected abstract void fly(ServerWorld world);

    @Override
    public void tick() {
        super.tick();
        if (getWorld() instanceof ServerWorld world) {
            fly(world);
        } else {
            glide();
        }
    }

    private void glide() {
        Vec3d step = getVelocity();
        Vec3d next = getPos().add(step);
        if (reported != null) {
            reported = reported.add(step);
            next = next.lerp(reported, CATCH_UP);
        }
        setPosition(next);
        setYaw(getYaw() + (float) (MathHelper.wrapDegrees(reportedYaw - getYaw()) * CATCH_UP));
        setPitch(getPitch() + (float) ((reportedPitch - getPitch()) * CATCH_UP));

        previouslyRolled = rolled;
        rolled += (float) (step.length() * ROLL + SLOWEST_ROLL);
        if (step.horizontalLengthSquared() > 1.0E-3) {
            rollsTowards = (float) (MathHelper.atan2(-step.x, step.z) * MathHelper.DEGREES_PER_RADIAN);
        }
    }

    /** How far it has rolled, in degrees. */
    public float rolled(float tickDelta) {
        return MathHelper.lerp(tickDelta, previouslyRolled, rolled);
    }

    /** The yaw of the way it rolls. */
    public float rollsTowards() {
        return rollsTowards;
    }

    @Override
    public void onSpawnPacket(EntitySpawnS2CPacket packet) {
        super.onSpawnPacket(packet);
        reportedYaw = getYaw();
        reportedPitch = getPitch();
    }

    @Override
    public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int interpolationSteps) {
        reported = new Vec3d(x, y, z);
        reportedYaw = yaw;
        reportedPitch = pitch;
        if (reported.squaredDistanceTo(getPos()) > JUMP * JUMP) {
            setPosition(reported);
            resetPosition();
        }
    }

    @Override
    public double getLerpTargetX() {
        return reported != null ? reported.x : getX();
    }

    @Override
    public double getLerpTargetY() {
        return reported != null ? reported.y : getY();
    }

    @Override
    public double getLerpTargetZ() {
        return reported != null ? reported.z : getZ();
    }

    @Override
    public float getLerpTargetYaw() {
        return reportedYaw;
    }

    @Override
    public float getLerpTargetPitch() {
        return reportedPitch;
    }

    /** The middle of the ball, which is what flies. */
    public Vec3d middle() {
        return getPos().add(0.0, getHeight() / 2.0, 0.0);
    }

    /** The number of the match it belongs to, or 0. */
    public int match() {
        return match;
    }

    public void setMatch(int match) {
        this.match = match;
    }

    /** A match ends when the game is closed, and its balls go with it. */
    @Override
    public boolean shouldSave() {
        return match == 0 && super.shouldSave();
    }

    @Override
    protected MoveEffect getMoveEffect() {
        return MoveEffect.NONE;
    }

    /** Nobody loses sight of a ball because it is small. */
    @Override
    public boolean shouldRender(double distance) {
        return distance < 160.0 * 160.0;
    }

    /** How fast somebody is flying or running. The game knows it only for whatever they sit on. */
    public static Vec3d speedOf(LivingEntity somebody) {
        Entity carrier = somebody.getVehicle();
        return carrier != null ? carrier.getVelocity() : somebody.getVelocity();
    }
}
