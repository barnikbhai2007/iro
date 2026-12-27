package com.wizardingcraft.spell.effect;

import com.wizardingcraft.broom.BroomCalling;
import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.entity.galeball.CinderEntity;
import com.wizardingcraft.mixin.ArrowAccessor;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Comparator;
import java.util.List;

/** Lodecall: things that lie about come flying in a golden arc, straight into the caster's bag. */
public final class LodecallSpell implements SpellEffect.Tap {
    private static final double REACH = 48.0;
    /** How far beside the line of sight something may lie: a little up close, more in the distance. */
    private static final double NEAR_MARGIN = 0.9;
    private static final double MARGIN_PER_BLOCK = 0.045;
    /** Whatever lies this close to the one that is called comes along. */
    private static final double HEAP = 2.5;
    private static final int MOST_THINGS = 16;
    private static final double BLOCKS_PER_TICK = 2.2;
    private static final int LEAST_TICKS = 8;
    private static final int MOST_TICKS = 20;
    private static final int BROOM_THREAD_TICKS = 24;

    private static final SoundMix CALL = SoundMix.of(SoundEvents.ITEM_TRIDENT_RETURN, 1.0F, 1.4F)
            .and(SoundEvents.ENTITY_ALLAY_ITEM_THROWN, 0.9F, 0.9F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.0F, 1.3F);
    private static final SoundMix ARRIVE = SoundMix.of(SoundEvents.ENTITY_ALLAY_ITEM_TAKEN, 0.8F, 1.1F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.7F, 1.5F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        if (cast.caster().isSneaking()) {
            return callBroom(cast);
        }
        List<Entity> heap = findHeap(cast);
        if (heap.isEmpty()) {
            return SpellCastResult.FIZZLE;
        }
        CALL.playOn(cast.caster());
        heap.forEach(thing -> summon(cast, thing));
        return SpellCastResult.SUCCESS;
    }

    private static SpellCastResult callBroom(SpellCastContext cast) {
        BroomEntity broom = BroomCalling.call(cast.caster());
        if (broom == null) {
            cast.caster().sendMessage(Text.translatable("message.wizardingcraft.broom.none").formatted(Formatting.GRAY), true);
            return SpellCastResult.FIZZLE;
        }
        CALL.playOn(cast.caster());
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.ARC, VfxPoint.on(broom, BroomEntity.SHAFT_HEIGHT))
                .target(VfxPoint.wandOf(cast.caster())).colorsOf(cast.spell()).intensity(1.5F).ticks(BROOM_THREAD_TICKS).build());
        return SpellCastResult.SUCCESS;
    }

    /** What lies closest to where the caster looks, together with everything right beside it. */
    private static List<Entity> findHeap(SpellCastContext cast) {
        Vec3d from = cast.from();
        HitResult end = SpellTargeting.findBlock(cast.caster(), from, cast.ahead(REACH), RaycastContext.FluidHandling.NONE);
        Box area = new Box(from, end.getPos()).expand(HEAP + NEAR_MARGIN + REACH * MARGIN_PER_BLOCK);
        List<Entity> around = cast.world().getOtherEntities(cast.caster(), area, thing -> canCall(cast.caster(), thing));
        Comparator<Entity> byAim = Comparator.comparingDouble(thing -> missedBy(cast, thing));
        return around.stream()
                .filter(thing -> missedBy(cast, thing) <= NEAR_MARGIN + MARGIN_PER_BLOCK * thing.getPos().distanceTo(from)
                        && SpellTargeting.isExposed(cast.caster(), from, thing))
                .min(byAim)
                .map(first -> around.stream()
                        .filter(thing -> thing.squaredDistanceTo(first) <= HEAP * HEAP)
                        .sorted(byAim).limit(MOST_THINGS).toList())
                .orElse(List.of());
    }

    private static double missedBy(SpellCastContext cast, Entity thing) {
        Vec3d way = thing.getBoundingBox().getCenter().subtract(cast.from());
        double along = Math.clamp(way.dotProduct(cast.aim()), 0.0, REACH);
        return way.distanceTo(cast.aim().multiply(along));
    }

    /** Dropped items, the Cinder, and arrows and tridents that stick somewhere and may be picked up. */
    private static boolean canCall(ServerPlayerEntity caster, Entity thing) {
        if (thing instanceof ItemEntity item) {
            return item.isAlive() && !item.getStack().isEmpty();
        }
        if (thing instanceof CinderEntity ball) {
            return ball.isFreeFor(caster);
        }
        return thing instanceof PersistentProjectileEntity arrow && ((ArrowAccessor) arrow).wizardingcraft$isStuck()
                && (arrow.pickupType == PersistentProjectileEntity.PickupPermission.ALLOWED
                || arrow.pickupType == PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY && caster.isCreative());
    }

    private static void summon(SpellCastContext cast, Entity thing) {
        Vec3d start = thing.getPos();
        double distance = start.distanceTo(cast.from());
        int ticks = Math.clamp((int) (distance / BLOCKS_PER_TICK), LEAST_TICKS, MOST_TICKS);
        double rise = Math.min(3.0, 0.4 + distance * 0.14);
        thing.stopRiding();
        if (thing instanceof ItemEntity item) {
            // Nobody else gets to pick it out of the air.
            item.setPickupDelay(ticks + 1);
        } else if (thing instanceof PersistentProjectileEntity arrow) {
            arrow.setNoClip(true);
        }
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.ARC, VfxPoint.at(thing.getBoundingBox().getCenter()))
                .target(VfxPoint.wandOf(cast.caster())).colorsOf(cast.spell()).intensity((float) rise).ticks(ticks + 6).build());
        carry(cast, thing, start, rise, 1, ticks);
    }

    private static void carry(SpellCastContext cast, Entity thing, Vec3d start, double rise, int tick, int ticks) {
        SpellTimers.after(cast.world(), 1, () -> {
            ServerPlayerEntity caster = cast.caster();
            if (thing.isRemoved() || caster.isRemoved() || !caster.isAlive() || thing.getWorld() != caster.getWorld()) {
                return;
            }
            double share = (double) tick / ticks;
            double gone = share * share * (3.0 - 2.0 * share);
            thing.setPosition(start.lerp(caster.getPos().add(0.0, caster.getHeight() * 0.5, 0.0), gone).add(0.0, Math.sin(gone * Math.PI) * rise, 0.0));
            thing.setVelocity(Vec3d.ZERO);
            thing.velocityDirty = true;
            thing.fallDistance = 0.0F;
            if (tick < ticks) {
                carry(cast, thing, start, rise, tick + 1, ticks);
            } else {
                handOver(caster, thing);
            }
        });
    }

    /** What does not fit into the bag is left at the caster's feet. */
    private static void handOver(ServerPlayerEntity caster, Entity thing) {
        ARRIVE.playOn(caster);
        if (thing instanceof ItemEntity item) {
            item.resetPickupDelay();
            item.onPlayerCollision(caster);
        } else if (thing instanceof PersistentProjectileEntity arrow) {
            arrow.onPlayerCollision(caster);
            arrow.setNoClip(false);
        } else if (thing instanceof CinderEntity ball) {
            ball.giveTo(caster);
        }
    }
}
