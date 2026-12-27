package com.wizardingcraft.spell.effect;

import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.HeldSpell;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.VehicleEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

/** Driftgrasp: lifts a creature, an item or a loose block and carries it wherever the caster looks. */
public final class DriftgraspSpell implements SpellEffect.Channel {
    private static final double RANGE = 16.0;
    private static final double MIN_DISTANCE = 3.0;
    private static final double MAX_DISTANCE = 14.0;
    /** Lets go once something has been dragged this far from the caster, for example by a minecart. */
    private static final double BREAKING_DISTANCE = 24.0;
    private static final float AIM_ASSIST = 0.35F;

    private static final SoundMix LIFT = SoundMix.of(SoundEvents.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 0.5F, 1.5F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 0.9F, 0.8F)
            .and(SoundEvents.ENTITY_BREEZE_INHALE, 0.5F, 1.2F);
    private static final SoundMix HUM = SoundMix.of(SoundEvents.BLOCK_BEACON_AMBIENT, 0.7F, 1.7F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.35F, 0.6F);
    private static final SoundMix LET_GO = SoundMix.of(SoundEvents.ENTITY_BREEZE_JUMP, 0.7F, 1.1F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_HIT, 0.8F, 0.7F);

    @Override
    public @Nullable HeldSpell begin(SpellCastContext cast) {
        Entity target = findTarget(cast);
        if (target == null) {
            return null;
        }
        target.stopRiding();
        LIFT.playAt(cast.world(), middleOf(target));
        double distance = MathHelper.clamp(middleOf(target).distanceTo(cast.from()), MIN_DISTANCE, MAX_DISTANCE);
        return new Grasp(target, distance);
    }

    private static @Nullable Entity findTarget(SpellCastContext cast) {
        EntityHitResult hit = SpellTargeting.findEntity(cast.caster(), cast.from(), cast.ahead(RANGE), AIM_ASSIST, DriftgraspSpell::canLift);
        return hit != null ? hit.getEntity() : loosenBlock(cast);
    }

    /** Whether this can be lifted at all. Clients ask too, to tell a Driftgrasp from an ordinary click. */
    public static boolean canLift(Entity entity) {
        if (entity instanceof PlayerEntity || SpellTargeting.isUnyielding(entity)) {
            return false;
        }
        if (entity instanceof ArmorStandEntity stand) {
            return !stand.isMarker();
        }
        return entity instanceof LivingEntity || entity instanceof ItemEntity || entity instanceof FallingBlockEntity
                || entity instanceof TntEntity || entity instanceof VehicleEntity;
    }

    /** Sand, gravel and the like come loose from wherever they lie. */
    private static @Nullable Entity loosenBlock(SpellCastContext cast) {
        BlockHitResult hit = SpellTargeting.findOutline(cast.caster(), cast.from(), cast.ahead(RANGE), RaycastContext.FluidHandling.NONE);
        if (hit.getType() == HitResult.Type.MISS) {
            return null;
        }
        BlockState state = cast.world().getBlockState(hit.getBlockPos());
        if (!(state.getBlock() instanceof FallingBlock) || !SpellTargeting.mayChange(cast.caster(), hit.getBlockPos())) {
            return null;
        }
        return FallingBlockEntity.spawnFromBlock(cast.world(), hit.getBlockPos(), state);
    }

    private static Vec3d middleOf(Entity entity) {
        return entity.getBoundingBox().getCenter();
    }

    /** One thing in the air. */
    private static final class Grasp implements HeldSpell.Scrollable {
        private static final double PULL = 0.35;
        private static final double MAX_SPEED = 1.8;
        private static final double METERS_PER_STEP = 1.0;
        private static final int RENEW_TICKS = 10;
        private static final int HUM_TICKS = 30;
        private static final int PICKUP_DELAY = 10;

        private final Entity target;
        private double distance;

        private Grasp(Entity target, double distance) {
            this.target = target;
            this.distance = distance;
        }

        @Override
        public void scroll(int steps) {
            distance = MathHelper.clamp(distance + steps * METERS_PER_STEP, MIN_DISTANCE, MAX_DISTANCE);
        }

        @Override
        public boolean tick(SpellCastContext cast, int heldTicks) {
            if (target.isRemoved() || !target.isAlive() || target.getWorld() != cast.world()
                    || middleOf(target).squaredDistanceTo(cast.from()) > BREAKING_DISTANCE * BREAKING_DISTANCE) {
                return false;
            }
            carry(holdingPoint(cast));
            if (heldTicks % RENEW_TICKS == 1) {
                show(cast, RENEW_TICKS + 6);
            }
            if (heldTicks % HUM_TICKS == 1) {
                HUM.playAt(cast.world(), middleOf(target));
            }
            return true;
        }

        /** Where the target should hang: along the caster's aim, but never inside a wall. */
        private Vec3d holdingPoint(SpellCastContext cast) {
            double halfSize = Math.max(target.getWidth(), target.getHeight()) * 0.5;
            Vec3d far = cast.ahead(distance + halfSize);
            HitResult wall = SpellTargeting.findBlock(cast.caster(), cast.from(), far, RaycastContext.FluidHandling.NONE);
            if (wall.getType() == HitResult.Type.MISS) {
                return cast.ahead(distance);
            }
            return cast.ahead(Math.max(1.0, wall.getPos().distanceTo(cast.from()) - halfSize));
        }

        private void carry(Vec3d to) {
            Vec3d pull = to.subtract(middleOf(target)).multiply(PULL);
            double speed = pull.length();
            target.setVelocity(speed > MAX_SPEED ? pull.multiply(MAX_SPEED / speed) : pull);
            target.velocityModified = true;
            target.onLanding();
            if (target instanceof ItemEntity item) {
                item.setPickupDelay(PICKUP_DELAY);
            } else if (target instanceof FallingBlockEntity block) {
                // It would crumble into an item after half a minute in the air.
                block.timeFalling = 1;
            } else if (target instanceof MobEntity mob) {
                mob.getNavigation().stop();
            }
        }

        private void show(SpellCastContext cast, int ticks) {
            SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.TETHER, VfxPoint.wandOf(cast.caster()))
                    .target(VfxPoint.on(target, target.getHeight() * 0.5)).colorsOf(cast.spell())
                    .effectId(SpellVfx.lastingId(cast.caster(), VfxType.TETHER))
                    .intensity(Math.max(target.getWidth(), target.getHeight()) * 0.5F + 0.25F).ticks(ticks).build());
        }

        @Override
        public void end(SpellCastContext cast, int heldTicks) {
            // Whatever speed it had, it keeps. That is how one throws things with this.
            LET_GO.playAt((ServerWorld) target.getWorld(), middleOf(target));
            show(cast, 4);
        }
    }
}
