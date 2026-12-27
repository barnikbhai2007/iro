package com.wizardingcraft.spell.effect;

import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.HeldSpell;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** Fogstep: a shape of fog runs out ahead while the key is held. Let go, and the caster is where it stood. */
public final class FogstepSpell implements SpellEffect.Charge {
    private static final double REACH = 24.0;
    private static final double FIRST_STEP = 4.0;
    private static final double BLOCKS_PER_TICK = 1.7;
    /** How far apart the spots are that are tried, from the far end back. */
    private static final double SEARCH_STEP = 0.5;
    private static final double NEAREST = 1.0;
    /** How far below the line of sight the ground may be. */
    private static final double DROP = 5.0;

    private static final SoundMix WHISPER = SoundMix.of(SoundEvents.ENTITY_PHANTOM_FLAP, 0.4F, 0.6F)
            .and(SoundEvents.ENTITY_BREEZE_IDLE_AIR, 0.5F, 0.7F);
    private static final SoundMix CRACK = SoundMix.of(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.2F, 0.7F)
            .and(SoundEvents.ENTITY_BREEZE_WHIRL, 1.0F, 1.2F)
            .and(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.5F, 0.6F)
            .and(SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, 1.0F, 0.8F);

    private static double reachAfter(int ticks) {
        return Math.min(REACH, FIRST_STEP + ticks * BLOCKS_PER_TICK);
    }

    @Override
    public HeldSpell gather(SpellCastContext cast) {
        WHISPER.playOn(cast.caster());
        return new Shape();
    }

    @Override
    public SpellCastResult release(SpellCastContext cast) {
        ServerPlayerEntity caster = cast.caster();
        Vec3d spot = findFooting(caster, cast.from(), cast.aim(), reachAfter(cast.chargeTicks()));
        if (spot == null) {
            return SpellCastResult.FIZZLE;
        }
        caster.stopRiding();
        Vec3d start = caster.getPos();
        caster.requestTeleport(spot.x, spot.y, spot.z);
        caster.setVelocity(Vec3d.ZERO);
        caster.velocityModified = true;
        caster.onLanding();
        showStep(cast.world(), caster, start, spot);
        return SpellCastResult.SUCCESS;
    }

    /** Fog folding in where somebody was and opening where they are now. */
    public static void showStep(ServerWorld world, LivingEntity walker, Vec3d start, Vec3d end) {
        CRACK.playAt(world, start.add(0.0, 1.0, 0.0), 1.15F);
        CRACK.playAt(world, end.add(0.0, 1.0, 0.0));
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.FOG, start).target(end)
                .colorsOf(SpellCatalog.FOGSTEP).intensity(walker.getHeight() / 1.8F).ticks(26).build());
    }

    /** The farthest place along a line where somebody could stand, or null. */
    public static @Nullable Vec3d findFooting(LivingEntity walker, Vec3d from, Vec3d aim, double reach) {
        BlockHitResult wall = SpellTargeting.findBlock(walker, from, from.add(aim.multiply(reach)), RaycastContext.FluidHandling.NONE);
        double clear = wall.getPos().distanceTo(from);
        for (double along = clear; along >= NEAREST; along -= SEARCH_STEP) {
            Vec3d spot = standBelow(walker, from.add(aim.multiply(along)));
            if (spot != null && spot.squaredDistanceTo(walker.getPos()) >= NEAREST) {
                return spot;
            }
        }
        return null;
    }

    private static @Nullable Vec3d standBelow(LivingEntity walker, Vec3d point) {
        World world = walker.getWorld();
        if (world.getFluidState(BlockPos.ofFloored(point)).isIn(FluidTags.WATER)) {
            return fits(walker, point) ? point : null;
        }
        // From just above, because the line of sight often ends right on the ground.
        BlockHitResult floor = SpellTargeting.findBlock(walker, point.add(0.0, 0.05, 0.0), point.add(0.0, -DROP, 0.0), RaycastContext.FluidHandling.ANY);
        return floor.getType() == HitResult.Type.MISS || floor.isInsideBlock() || !fits(walker, floor.getPos()) ? null : floor.getPos();
    }

    private static boolean fits(LivingEntity walker, Vec3d feet) {
        World world = walker.getWorld();
        Box body = walker.getDimensions(EntityPose.STANDING).getBoxAt(feet).contract(1.0E-3);
        return world.getWorldBorder().contains(body) && world.isSpaceEmpty(walker, body)
                && BlockPos.stream(body.expand(0.0, 0.1, 0.0)).noneMatch(pos ->
                        world.getFluidState(pos).isIn(FluidTags.LAVA) || world.getBlockState(pos).isIn(BlockTags.FIRE));
    }

    /** What is seen while it is held. */
    private static final class Shape implements HeldSpell {
        private static final int RENEW_TICKS = 2;
        private static final int WHISPER_TICKS = 12;

        @Override
        public boolean tick(SpellCastContext cast, int heldTicks) {
            if (heldTicks % RENEW_TICKS == 0) {
                Vec3d spot = findFooting(cast.caster(), cast.from(), cast.aim(), reachAfter(heldTicks));
                if (spot != null) {
                    show(cast, spot, 6);
                }
            }
            if (heldTicks % WHISPER_TICKS == 0) {
                WHISPER.playOn(cast.caster());
            }
            return true;
        }

        @Override
        public void end(SpellCastContext cast, int heldTicks) {
            Vec3d spot = findFooting(cast.caster(), cast.from(), cast.aim(), reachAfter(heldTicks));
            show(cast, spot == null ? cast.caster().getPos() : spot, 1);
        }

        private static void show(SpellCastContext cast, Vec3d spot, int ticks) {
            Entity caster = cast.caster();
            SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.SILHOUETTE, VfxPoint.at(spot))
                    .target(spot.add(Vec3d.fromPolar(0.0F, caster.getYaw()))).colorsOf(cast.spell())
                    .effectId(SpellVfx.lastingId(caster, VfxType.SILHOUETTE)).ticks(ticks).build());
        }
    }
}
