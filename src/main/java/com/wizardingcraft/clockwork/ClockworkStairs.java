package com.wizardingcraft.clockwork;

import com.wizardingcraft.block.entity.ClockworkStairBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/** Finds the Clockwork Stairs near somebody. Most worlds have none, and then this costs next to nothing. */
public final class ClockworkStairs {
    /** Every world carries the list of its stairs. */
    public interface Holder {
        List<ClockworkStairBlockEntity> wizardingcraft$stairs();
    }

    private ClockworkStairs() {
    }

    public static List<ClockworkStairBlockEntity> in(World world) {
        return ((Holder) world).wizardingcraft$stairs();
    }

    /** Lets a step end on the stairs, or at their railings. */
    public static Vec3d guide(Entity entity, Vec3d step) {
        List<ClockworkStairBlockEntity> stairs = in(entity.getWorld());
        // A player's own game has already decided where they go.
        if (stairs.isEmpty() || entity instanceof ServerPlayerEntity) {
            return step;
        }
        Vec3d guided = step;
        for (ClockworkStairBlockEntity stair : stairs) {
            if (stair.isNear(entity)) {
                boolean flies = entity instanceof PlayerEntity player && player.getAbilities().flying;
                guided = stair.guide(entity.getPos(), guided, entity.getWidth() / 2.0, !flies);
            }
        }
        return guided;
    }

    /** Whether the steps of a stair are below somebody, so that they are not flying. */
    public static boolean isUnder(Entity entity, double slack) {
        for (ClockworkStairBlockEntity stair : in(entity.getWorld())) {
            if (stair.isNear(entity) && stair.isUnder(entity.getPos(), slack)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the steps of a stair are at most this far below a place. */
    public static boolean hasFloor(Entity entity, double offsetX, double offsetZ, double reach) {
        for (ClockworkStairBlockEntity stair : in(entity.getWorld())) {
            if (stair.isNear(entity) && stair.hasFloor(entity.getPos().add(offsetX, 0.0, offsetZ), reach)) {
                return true;
            }
        }
        return false;
    }
}
