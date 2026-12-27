package com.wizardingcraft.spell.clash;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.spell.SpellDuelist;
import com.wizardingcraft.spell.SpellTargeting;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Watches every bolt in the air, and locks two together when they meet head on. */
public final class SpellClashes {
    /** How close two bolts have to pass each other, in blocks. */
    private static final double MEETING_DISTANCE = 1.6;
    /** Cosine of the angle between two bolts that still counts as head on. */
    private static final double HEAD_ON = -0.5;
    /** How far away, and how far beside its path, a duelist notices a bolt. */
    private static final double SIGHT = 40.0;
    private static final double SIGHT_MARGIN = 1.5;

    private static final List<SpellBoltEntity> FLYING = new ArrayList<>();
    private static final List<SpellClash> CLASHES = new ArrayList<>();

    private SpellClashes() {
    }

    public static void registerLifecycle() {
        ServerTickEvents.START_WORLD_TICK.register(SpellClashes::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            FLYING.clear();
            CLASHES.clear();
        });
    }

    /** A bolt has just been fired. */
    public static void watch(SpellBoltEntity bolt) {
        if (!(bolt.getWorld() instanceof ServerWorld world) || !WizardingCraft.config().enableSpellClash()) {
            return;
        }
        FLYING.add(bolt);
        Vec3d from = bolt.getPos();
        Vec3d way = bolt.getVelocity().normalize();
        for (Entity other : world.getOtherEntities(bolt.getOwner(), new Box(from, from.add(way.multiply(SIGHT))).expand(SIGHT_MARGIN),
                entity -> entity instanceof SpellDuelist && entity.isAlive())) {
            Vec3d there = other.getBoundingBox().getCenter().subtract(from);
            double along = there.dotProduct(way);
            if (along > 0.0 && there.distanceTo(way.multiply(along)) < SIGHT_MARGIN + other.getWidth() * 0.5) {
                ((SpellDuelist) other).faceBolt(bolt);
            }
        }
    }

    public static boolean isClashing(Entity duelist) {
        SpellClash clash = find(duelist);
        return clash != null && !clash.isOver();
    }

    /**
     * Somebody pressed the cast key.
     *
     * @return whether they are in a clash, or only just out of one, and pushed instead of casting something
     */
    public static boolean push(Entity duelist) {
        SpellClash clash = find(duelist);
        if (clash != null) {
            clash.push(duelist);
        }
        return clash != null;
    }

    private static @Nullable SpellClash find(Entity duelist) {
        for (SpellClash clash : CLASHES) {
            if (clash.involves(duelist)) {
                return clash;
            }
        }
        return null;
    }

    /** Before anything moves, so that two bolts are caught in the tick in which they would pass each other. */
    private static void tick(ServerWorld world) {
        if (FLYING.isEmpty() && CLASHES.isEmpty() || !world.getTickManager().shouldTick()) {
            return;
        }
        FLYING.removeIf(Entity::isRemoved);
        List<SpellBoltEntity> here = FLYING.stream().filter(bolt -> bolt.getWorld() == world).toList();
        for (int i = 0; i < here.size(); i++) {
            for (int j = i + 1; j < here.size(); j++) {
                lock(world, here.get(i), here.get(j));
            }
        }
        CLASHES.removeIf(clash -> clash.world() == world && !clash.tick());
    }

    private static void lock(ServerWorld world, SpellBoltEntity one, SpellBoltEntity other) {
        if (one.isRemoved() || other.isRemoved() || !(one.getOwner() instanceof LivingEntity first) || !(other.getOwner() instanceof LivingEntity second)
                || first == second || !first.isAlive() || !second.isAlive() || SpellTargeting.isFriend(first, second)
                || find(first) != null || find(second) != null) {
            return;
        }
        Vec3d gap = other.getPos().subtract(one.getPos());
        Vec3d closing = other.getVelocity().subtract(one.getVelocity());
        double agreement = one.getVelocity().normalize().dotProduct(other.getVelocity().normalize());
        if (agreement > HEAD_ON || closing.lengthSquared() < 1.0E-6) {
            return;
        }
        double when = MathHelper.clamp(-gap.dotProduct(closing) / closing.lengthSquared(), 0.0, 1.0);
        if (gap.add(closing.multiply(when)).length() > MEETING_DISTANCE) {
            return;
        }
        Vec3d meeting = one.getPos().add(one.getVelocity().multiply(when)).lerp(other.getPos().add(other.getVelocity().multiply(when)), 0.5);
        CLASHES.add(new SpellClash(world, one, first, other, second, meeting));
        // Whatever else the two have in the air goes into it as well.
        for (SpellBoltEntity bolt : List.copyOf(FLYING)) {
            if (bolt.getOwner() == first || bolt.getOwner() == second) {
                bolt.discard();
            }
        }
    }
}
