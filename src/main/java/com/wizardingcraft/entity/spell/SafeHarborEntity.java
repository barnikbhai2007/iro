package com.wizardingcraft.entity.spell;

import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Ownable;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** The dome of a Safe Harbor. Monsters and their missiles stay out, friends inside slowly heal. */
public class SafeHarborEntity extends Entity implements Ownable {
    public static final double RADIUS = 7.0;
    public static final int LIFETIME = 200;
    /** The last ticks, in which the dome fades and no longer holds anything back. */
    public static final int FADE_TICKS = 12;

    private static final TrackedData<Long> ENDS_AT = DataTracker.registerData(SafeHarborEntity.class, TrackedDataHandlerRegistry.LONG);
    private static final double PUSH = 0.45;
    private static final int HEAL_INTERVAL = 20;
    private static final float HEALING = 1.0F;
    private static final double BOUNCE = 0.55;

    private static final SoundMix BUMP = SoundMix.of(SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, 1.0F, 0.8F)
            .and(SoundEvents.ITEM_SHIELD_BLOCK, 0.4F, 1.6F);
    private static final SoundMix FADE = SoundMix.of(SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.2F, 1.1F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, 0.8F, 0.6F);

    private @Nullable LivingEntity caster;

    public SafeHarborEntity(EntityType<? extends SafeHarborEntity> type, World world) {
        super(type, world);
        this.noClip = true;
        setNoGravity(true);
    }

    /** Puts one up. Each caster can only keep one, so an older one fades. */
    public static SafeHarborEntity raise(SpellCastContext cast, Vec3d at) {
        ServerWorld world = cast.world();
        for (SafeHarborEntity older : world.getEntitiesByType(ModEntities.SAFE_HARBOR, harbor -> harbor.caster == cast.caster())) {
            older.fade();
        }
        SafeHarborEntity harbor = new SafeHarborEntity(ModEntities.SAFE_HARBOR, world);
        harbor.caster = cast.caster();
        harbor.refreshPositionAndAngles(at.x, at.y, at.z, cast.caster().getYaw(), 0.0F);
        harbor.dataTracker.set(ENDS_AT, world.getTime() + LIFETIME);
        world.spawnEntity(harbor);
        return harbor;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(ENDS_AT, 0L);
    }

    @Override
    public @Nullable Entity getOwner() {
        return caster;
    }

    /** Counted in world time, so that somebody who walks up halfway through sees the same as everyone else. */
    public int ticksLeft() {
        return (int) (dataTracker.get(ENDS_AT) - getWorld().getTime());
    }

    /** Starts to go out now, whatever time it had left. */
    public void fade() {
        if (ticksLeft() > FADE_TICKS) {
            dataTracker.set(ENDS_AT, getWorld().getTime() + FADE_TICKS);
        }
    }

    public boolean covers(Vec3d point) {
        return point.squaredDistanceTo(getPos()) < RADIUS * RADIUS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(getWorld() instanceof ServerWorld world)) {
            return;
        }
        if (ticksLeft() == FADE_TICKS) {
            FADE.playAt(world, getPos().add(0.0, 2.0, 0.0));
        }
        if (ticksLeft() <= 0) {
            discard();
        } else if (ticksLeft() > FADE_TICKS) {
            turnAwayMissiles(world);
            keepMonstersOut(world);
            if (age % HEAL_INTERVAL == 0) {
                healFriends(world);
            }
        }
    }

    private void turnAwayMissiles(ServerWorld world) {
        for (ProjectileEntity missile : world.getEntitiesByClass(ProjectileEntity.class, getBoundingBox().expand(RADIUS + 4.0), Entity::isAlive)) {
            Vec3d from = missile.getPos();
            Vec3d velocity = missile.getVelocity();
            if (covers(from) || missile.getOwner() != null && isWelcome(missile.getOwner()) || !passesThrough(from, velocity)) {
                continue;
            }
            Vec3d normal = from.subtract(getPos()).normalize();
            Vec3d turned = velocity.subtract(normal.multiply(2.0 * velocity.dotProduct(normal))).multiply(BOUNCE);
            missile.deflect((projectile, deflector, random) -> {
                projectile.setVelocity(turned);
                projectile.velocityDirty = true;
            }, this, missile.getOwner(), false);
            bump(world, getPos().add(normal.multiply(RADIUS)));
        }
    }

    /** Whether something outside is about to come in, including things fast enough to cross in one step. */
    private boolean passesThrough(Vec3d from, Vec3d velocity) {
        double speedSquared = velocity.lengthSquared();
        if (speedSquared < 1.0E-6) {
            return false;
        }
        double nearest = Math.clamp(getPos().subtract(from).dotProduct(velocity) / speedSquared, 0.0, 1.0);
        return covers(from.add(velocity.multiply(nearest)));
    }

    private void keepMonstersOut(ServerWorld world) {
        for (LivingEntity creature : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(RADIUS + 1.0),
                creature -> creature instanceof Monster && creature.isAlive() && !SpellTargeting.isUnyielding(creature))) {
            Vec3d middle = creature.getPos().add(0.0, creature.getHeight() * 0.5, 0.0);
            double depth = RADIUS + creature.getWidth() * 0.5 - middle.distanceTo(getPos());
            if (depth <= 0.0) {
                continue;
            }
            Vec3d out = new Vec3d(creature.getX() - getX(), 0.0, creature.getZ() - getZ());
            out = out.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : out.normalize();
            // Those it was raised right on top of are thrown out faster than those leaning on its wall.
            double push = PUSH + Math.min(depth, RADIUS) * 0.12;
            creature.setVelocity(out.x * push, depth > 1.0 ? 0.25 : Math.max(0.0, creature.getVelocity().y), out.z * push);
            creature.velocityModified = true;
            if ((age + creature.getId()) % 10 == 0) {
                bump(world, getPos().add(out.multiply(RADIUS)).add(0.0, creature.getHeight() * 0.6, 0.0));
            }
        }
    }

    private void healFriends(ServerWorld world) {
        for (LivingEntity friend : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(RADIUS),
                creature -> creature.isAlive() && covers(creature.getPos()) && isWelcome(creature))) {
            if (friend.getHealth() < friend.getMaxHealth()) {
                friend.heal(HEALING);
                SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.HELIX, VfxPoint.on(friend, 0.0))
                        .colors(0xD7F0FF, 0xFFE9C2).intensity(friend.getWidth() * 0.6F + 0.1F).ticks(16).build());
            }
        }
    }

    /** The caster, their friends and pets, and any player who is not in a fight with them. */
    private boolean isWelcome(Entity entity) {
        if (caster == null) {
            return false;
        }
        return SpellTargeting.isFriend(caster, entity) || entity instanceof PlayerEntity player
                && player.getScoreboardTeam() == caster.getScoreboardTeam()
                && player.getAttacker() != caster && caster.getAttacker() != player;
    }

    private static void bump(ServerWorld world, Vec3d at) {
        BUMP.playAt(world, at);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, at)
                .colorsOf(SpellCatalog.SAFE_HARBOR).intensity(0.7F).ticks(12).build());
    }

    @Override
    public boolean shouldSave() {
        return false;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        // Never saved, see shouldSave.
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        // Never saved, see shouldSave.
    }
}
