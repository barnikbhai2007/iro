package com.wizardingcraft.spell.effect;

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
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Hearthroar: a fan of furnace flame. Lights what is meant to burn and melts ice, but never sets the floor on fire. */
public final class HearthroarSpell implements SpellEffect.Tap {
    private static final double REACH = 8.0;
    private static final double HALF_ANGLE = Math.toRadians(30.0);
    private static final float DAMAGE = 3.0F;
    private static final float BURN_SECONDS = 6.0F;
    /** How fast the front of the flame rolls out, in blocks per tick. */
    private static final double SPREAD = 1.1;

    private static final SoundMix ROAR = SoundMix.of(SoundEvents.ENTITY_BLAZE_SHOOT, 1.2F, 0.6F)
            .and(SoundEvents.ITEM_FIRECHARGE_USE, 1.1F, 0.7F)
            .and(SoundEvents.ENTITY_ENDER_DRAGON_SHOOT, 0.4F, 1.3F)
            .and(SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE, 1.5F, 0.8F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        if (cast.caster().isSubmergedIn(FluidTags.WATER)) {
            return SpellCastResult.FIZZLE;
        }
        Vec3d tip = cast.from();
        for (LivingEntity target : SpellTargeting.findInCone(cast.caster(), tip, cast.aim(), REACH, HALF_ANGLE,
                creature -> SpellTargeting.canHarm(cast.caster(), creature))) {
            SpellTimers.after(cast.world(), delayTo(target.getPos().distanceTo(tip)), () -> scorch(cast, tip, target));
        }
        warmBlocks(cast, tip);

        ROAR.playOn(cast.caster());
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.FLAME_FAN, VfxPoint.wandOf(cast.caster()))
                .target(cast.ahead(REACH)).colorsOf(cast.spell()).intensity((float) REACH).ticks(18).build());
        return SpellCastResult.SUCCESS;
    }

    private static int delayTo(double distance) {
        return (int) (distance / SPREAD);
    }

    private static void scorch(SpellCastContext cast, Vec3d tip, LivingEntity target) {
        if (!target.isAlive() || target.getWorld() != cast.world() || MirrorwardSpell.turnsAside(target, tip)) {
            return;
        }
        target.damage(ModDamageTypes.source(ModDamageTypes.FLAME, cast.caster(), cast.caster()), DAMAGE * cast.power());
        target.setOnFireFor(BURN_SECONDS * cast.power());
    }

    private static void warmBlocks(SpellCastContext cast, Vec3d tip) {
        ServerWorld world = cast.world();
        BlockPos middle = BlockPos.ofFloored(tip);
        int reach = (int) REACH;
        for (BlockPos near : BlockPos.iterateOutwards(middle, reach, reach, reach)) {
            BlockState state = world.getBlockState(near);
            if (!Kindling.canCatch(state) && !Kindling.canMelt(state)) {
                continue;
            }
            Vec3d center = near.toCenterPos();
            BlockPos pos = near.toImmutable();
            if (SpellTargeting.isInCone(center, tip, cast.aim(), REACH + 0.5, HALF_ANGLE) && SpellTargeting.mayChange(cast.caster(), pos)
                    && SpellTargeting.isExposed(cast.caster(), tip, pos)) {
                SpellTimers.after(world, delayTo(center.distanceTo(tip)), () -> Kindling.heat(world, pos));
            }
        }
    }
}
