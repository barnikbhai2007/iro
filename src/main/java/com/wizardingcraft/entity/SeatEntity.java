package com.wizardingcraft.entity;

import com.wizardingcraft.block.Sittable;
import com.wizardingcraft.registry.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** An invisible seat that holds one player on a chair or bench and vanishes when they get up. */
public class SeatEntity extends Entity {
    public SeatEntity(EntityType<? extends SeatEntity> type, World world) {
        super(type, world);
        noClip = true;
        setNoGravity(true);
    }

    /** Sits a player down on a block, unless somebody is there already. */
    public static ActionResult sit(World world, BlockPos pos, PlayerEntity player, double height) {
        if (player.isSneaking() || player.hasVehicle() || !world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (!world.getEntitiesByClass(SeatEntity.class, new Box(pos), Entity::hasPassengers).isEmpty()) {
            return ActionResult.CONSUME;
        }
        SeatEntity seat = new SeatEntity(ModEntities.SEAT, world);
        seat.setPosition(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5);
        world.spawnEntity(seat);
        player.startRiding(seat);
        return ActionResult.CONSUME;
    }

    @Override
    public void tick() {
        if (!getWorld().isClient && (!hasPassengers() || !(getBlockStateAtPos().getBlock() instanceof Sittable))) {
            discard();
        }
    }

    /** Stands the player on top of the seat rather than beside it, where a table may be. */
    @Override
    public Vec3d updatePassengerForDismount(LivingEntity passenger) {
        return new Vec3d(getX(), getBlockY() + 1.0, getZ());
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        // Nothing to track: a seat has no state of its own.
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        // Seats are never saved.
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        // Seats are never saved.
    }
}
