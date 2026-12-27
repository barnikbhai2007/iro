package com.wizardingcraft.spell.effect;

import com.wizardingcraft.block.MagicalCauldronBlock;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.LeveledCauldronBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.event.GameEvent;

import java.util.HashSet;
import java.util.Set;

/** Breakwater: an arc of seawater that douses, shoves, scalds what cannot stand water, and fills cauldrons. */
public final class BreakwaterSpell implements SpellEffect.Tap {
    private static final double SPEED = 1.35;
    private static final double GRAVITY = 0.075;
    private static final int FLIGHT_TICKS = 14;
    private static final double WIDTH = 0.8;
    private static final double SHOVE = 0.95;
    private static final float SCALD = 10.0F;
    private static final int SPLASH_RADIUS = 1;

    private static final SoundMix GUSH = SoundMix.of(SoundEvents.ITEM_TRIDENT_RIPTIDE_1.value(), 0.8F, 1.3F)
            .and(SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.7F, 1.1F)
            .and(SoundEvents.ITEM_BUCKET_EMPTY, 1.0F, 0.8F);
    private static final SoundMix SPLASH = SoundMix.of(SoundEvents.ENTITY_GENERIC_SPLASH, 0.8F, 1.0F)
            .and(SoundEvents.AMBIENT_UNDERWATER_EXIT, 0.7F, 1.2F);
    private static final SoundMix SOAK = SoundMix.of(SoundEvents.ENTITY_PLAYER_SPLASH, 0.8F, 0.9F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        Vec3d from = cast.from();
        Vec3d velocity = cast.aim().multiply(SPEED * cast.velocity());
        Set<Entity> soaked = new HashSet<>();

        int ticks = 0;
        boolean landed = false;
        while (ticks < FLIGHT_TICKS && !landed) {
            Vec3d start = at(from, velocity, ticks);
            HitResult wall = SpellTargeting.findBlock(cast.caster(), start, at(from, velocity, ticks + 1), RaycastContext.FluidHandling.NONE);
            landed = wall.getType() == HitResult.Type.BLOCK;
            ticks++;
            Vec3d end = wall.getPos();
            boolean splashes = landed;
            SpellTimers.after(cast.world(), ticks, () -> {
                washOver(cast, start, end, soaked);
                if (splashes) {
                    splash(cast, end, velocity);
                }
            });
        }

        GUSH.playOn(cast.caster());
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.WATER_JET, VfxPoint.wandOf(cast.caster()))
                .target(at(from, velocity, ticks)).colorsOf(cast.spell()).intensity((float) (GRAVITY * ticks * ticks / 4.0))
                .balance((float) ticks / FLIGHT_TICKS).ticks(ticks + 9).build());
        return SpellCastResult.SUCCESS;
    }

    /** Where the front of the water is after a while. */
    private static Vec3d at(Vec3d from, Vec3d velocity, int ticks) {
        return from.add(velocity.multiply(ticks)).add(0.0, -0.5 * GRAVITY * ticks * ticks, 0.0);
    }

    private static void washOver(SpellCastContext cast, Vec3d start, Vec3d end, Set<Entity> soaked) {
        Box reach = new Box(start, end).expand(WIDTH);
        for (Entity target : cast.world().getOtherEntities(cast.caster(), reach, entity -> entity.isAlive() && !entity.isSpectator())) {
            if (soaked.add(target) && !MirrorwardSpell.turnsAside(target, cast.from())) {
                soak(cast, target, end.subtract(start));
            }
        }
        for (BlockPos pos : BlockPos.iterate(BlockPos.ofFloored(start.lerp(end, 0.5)).add(-1, -1, -1), BlockPos.ofFloored(start.lerp(end, 0.5)).add(1, 1, 1))) {
            douse(cast, pos);
        }
    }

    private static void soak(SpellCastContext cast, Entity target, Vec3d flow) {
        if (target.isOnFire()) {
            target.extinguishWithSound();
        }
        if (SpellTargeting.isFriend(cast.caster(), target)) {
            return;
        }
        if (!(target instanceof LivingEntity living)) {
            target.addVelocity(flow.multiply(SHOVE * 0.4));
            target.velocityModified = true;
            return;
        }
        if (!SpellTargeting.canHarm(cast.caster(), living)) {
            return;
        }
        SOAK.playOn(living);
        if (living.hurtByWater()) {
            living.damage(ModDamageTypes.source(ModDamageTypes.BRINE, cast.caster(), cast.caster()), SCALD * cast.power());
        }
        Vec3d push = flow.normalize();
        living.takeKnockback(SHOVE * cast.power(), -push.x, -push.z);
        living.velocityModified = true;
    }

    private static void splash(SpellCastContext cast, Vec3d at, Vec3d velocity) {
        ServerWorld world = cast.world();
        SPLASH.playAt(world, at);
        Vec3d inside = at.add(velocity.normalize().multiply(0.05));
        for (BlockPos pos : BlockPos.iterateOutwards(BlockPos.ofFloored(inside), SPLASH_RADIUS, SPLASH_RADIUS, SPLASH_RADIUS)) {
            douse(cast, pos);
            moisten(cast, pos);
        }
        fillCauldron(cast, BlockPos.ofFloored(inside));
    }

    private static void douse(SpellCastContext cast, BlockPos pos) {
        if (Kindling.isAlight(cast.world().getBlockState(pos)) && SpellTargeting.mayChange(cast.caster(), pos)) {
            Kindling.quench(cast.world(), pos.toImmutable());
        }
    }

    private static void moisten(SpellCastContext cast, BlockPos pos) {
        BlockState state = cast.world().getBlockState(pos);
        if (state.isOf(Blocks.FARMLAND) && state.get(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE
                && SpellTargeting.mayChange(cast.caster(), pos)) {
            cast.world().setBlockState(pos, state.with(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.NOTIFY_LISTENERS);
        }
    }

    private static void fillCauldron(SpellCastContext cast, BlockPos pos) {
        ServerWorld world = cast.world();
        BlockState pot = world.getBlockState(pos);
        if (!hasRoom(pot) || !SpellTargeting.mayChange(cast.caster(), pos)) {
            return;
        }
        if (MagicalCauldronBlock.hasRoom(pot)) {
            MagicalCauldronBlock.fill(world, pos, pot);
            return;
        }
        world.setBlockState(pos, Blocks.WATER_CAULDRON.getDefaultState().with(LeveledCauldronBlock.LEVEL, LeveledCauldronBlock.MAX_LEVEL));
        world.playSound(null, pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 1.0F, 1.0F);
        world.emitGameEvent(cast.caster(), GameEvent.FLUID_PLACE, pos);
    }

    /** Whether this is a cauldron that water can still go into. */
    public static boolean hasRoom(BlockState state) {
        return MagicalCauldronBlock.hasRoom(state) || state.isOf(Blocks.CAULDRON)
                || state.isOf(Blocks.WATER_CAULDRON) && state.get(LeveledCauldronBlock.LEVEL) < LeveledCauldronBlock.MAX_LEVEL;
    }
}
