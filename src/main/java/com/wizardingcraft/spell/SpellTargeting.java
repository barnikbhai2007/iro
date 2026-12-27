package com.wizardingcraft.spell;

import com.wizardingcraft.registry.ModTags;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

/** Finds what a spell is aimed at, and whom it may touch. */
public final class SpellTargeting {
    private SpellTargeting() {
    }

    /** The first solid block along a line, or a miss at its end. */
    public static BlockHitResult findBlock(Entity viewer, Vec3d from, Vec3d to, RaycastContext.FluidHandling fluids) {
        return viewer.getWorld().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, fluids, viewer));
    }

    /** Like {@link #findBlock}, but also stops at things without a solid body, such as fire and grass. */
    public static BlockHitResult findOutline(Entity viewer, Vec3d from, Vec3d to, RaycastContext.FluidHandling fluids) {
        return viewer.getWorld().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.OUTLINE, fluids, viewer));
    }

    /**
     * The first wanted entity along a line that no solid block hides.
     *
     * @param margin how far the line may miss it by
     */
    public static @Nullable EntityHitResult findEntity(Entity viewer, Vec3d from, Vec3d to, float margin, Predicate<Entity> wanted) {
        HitResult wall = findBlock(viewer, from, to, RaycastContext.FluidHandling.NONE);
        Vec3d end = wall.getType() == HitResult.Type.MISS ? to : wall.getPos();
        Box area = new Box(from, end).expand(1.0 + margin);
        return ProjectileUtil.getEntityCollision(viewer.getWorld(), viewer, from, end, area,
                entity -> entity != viewer && !entity.isSpectator() && wanted.test(entity), margin);
    }

    /** Every creature within a cone that has a clear line to its tip. */
    public static List<LivingEntity> findInCone(Entity caster, Vec3d tip, Vec3d axis, double reach, double halfAngle,
                                                Predicate<LivingEntity> wanted) {
        return findInCone(caster, LivingEntity.class, tip, axis, reach, halfAngle, wanted);
    }

    /** Everything of one kind within a cone that has a clear line to its tip. */
    public static <T extends Entity> List<T> findInCone(Entity caster, Class<T> kind, Vec3d tip, Vec3d axis, double reach, double halfAngle,
                                                        Predicate<? super T> wanted) {
        Box area = new Box(tip, tip).expand(reach + 1.0);
        return caster.getWorld().getEntitiesByClass(kind, area, target -> target != caster && !target.isSpectator()
                && isInCone(nearestPoint(target.getBoundingBox(), tip, axis), tip, axis, reach, halfAngle)
                && wanted.test(target) && isExposed(caster, tip, target));
    }

    public static boolean isInCone(Vec3d point, Vec3d tip, Vec3d axis, double reach, double halfAngle) {
        Vec3d way = point.subtract(tip);
        double distance = way.length();
        return distance <= reach && (distance < 0.6 || way.dotProduct(axis) >= Math.cos(halfAngle) * distance);
    }

    /** The point of a box closest to the axis of a cone, near enough. */
    private static Vec3d nearestPoint(Box box, Vec3d tip, Vec3d axis) {
        double along = Math.max(0.0, box.getCenter().subtract(tip).dotProduct(axis));
        Vec3d onAxis = tip.add(axis.multiply(along));
        return new Vec3d(Math.clamp(onAxis.x, box.minX, box.maxX), Math.clamp(onAxis.y, box.minY, box.maxY), Math.clamp(onAxis.z, box.minZ, box.maxZ));
    }

    /** Whether any part of a creature can be reached from a point: its middle, its head or its feet. */
    public static boolean isExposed(Entity viewer, Vec3d from, Entity target) {
        Box box = target.getBoundingBox();
        for (double height : new double[] {0.5, 0.9, 0.1}) {
            Vec3d spot = new Vec3d(target.getX(), box.minY + box.getLengthY() * height, target.getZ());
            if (findBlock(viewer, from, spot, RaycastContext.FluidHandling.NONE).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    /** Whether nothing solid stands between a point and a block. The block itself does not count. */
    public static boolean isExposed(Entity viewer, Vec3d from, BlockPos target) {
        BlockHitResult hit = findBlock(viewer, from, target.toCenterPos(), RaycastContext.FluidHandling.NONE);
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(target);
    }

    /** Oneself, one's team, one's pets, and whatever one is riding. */
    public static boolean isFriend(Entity caster, Entity other) {
        return other == caster || caster.isTeammate(other) || other.isConnectedThroughVehicle(caster)
                || other instanceof Tameable pet && pet.getOwnerUuid() != null && pet.getOwnerUuid().equals(caster.getUuid());
    }

    /** Whether a spell may do somebody harm. Respects teams, pets and the server's PvP setting. */
    public static boolean canHarm(@Nullable Entity caster, Entity target) {
        if (!target.isAlive() || target.isInvulnerable() || target.isSpectator()) {
            return false;
        }
        if (target instanceof PlayerEntity player && (player.getAbilities().invulnerable
                || caster instanceof PlayerEntity attacker && !attacker.shouldDamagePlayer(player))) {
            return false;
        }
        return caster == null || !isFriend(caster, target) || target instanceof PlayerEntity && target != caster;
    }

    /** Whether a spell can hold, lift or slay this at all. */
    public static boolean isUnyielding(Entity target) {
        return target.getType().isIn(ModTags.UNYIELDING);
    }

    /** Whether this caster may change a block: spawn protection, adventure mode and the world border all count. */
    public static boolean mayChange(PlayerEntity caster, BlockPos pos) {
        World world = caster.getWorld();
        return caster.canModifyBlocks() && caster.canModifyAt(world, pos);
    }
}
