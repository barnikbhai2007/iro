package com.wizardingcraft.entity;

import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.item.ThrownBrewItem;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/** A bottle of Calmwater Philtre or Lullwater on its way. */
public class ThrownBrewEntity extends ThrownItemEntity {
    public static final float REACH = 4.5F;
    private static final double GRAVITY = 0.05;
    private static final SoundMix BREAKS = SoundMix.of(SoundEvents.ENTITY_SPLASH_POTION_BREAK, 1.0F, 0.95F).and(SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 0.7F, 1.4F)
            .and(SoundEvents.ENTITY_GENERIC_SPLASH, 0.4F, 1.2F);

    public ThrownBrewEntity(EntityType<? extends ThrownBrewEntity> type, World world) {
        super(type, world);
    }

    public ThrownBrewEntity(World world, LivingEntity thrower) {
        super(ModEntities.THROWN_BREW, thrower, world);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.BREWS.get(Brew.LULLWATER);
    }

    @Override
    protected double getGravity() {
        return GRAVITY;
    }

    @Override
    protected void onCollision(HitResult hit) {
        super.onCollision(hit);
        if (!(getWorld() instanceof ServerWorld world)) {
            return;
        }
        if (getStack().getItem() instanceof ThrownBrewItem bottle) {
            spill(world, bottle.brew());
        }
        discard();
    }

    private void spill(ServerWorld world, Brew brew) {
        BREAKS.playAt(world, getPos());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BREW_CLOUD, getPos()).colors(brew.color(), brew.shine()).intensity(REACH).ticks(70).build());
        Box around = getBoundingBox().expand(REACH, REACH * 0.6, REACH);
        for (LivingEntity touched : world.getEntitiesByClass(LivingEntity.class, around, LivingEntity::isAlive)) {
            if (touched != getOwner() && touched.squaredDistanceTo(this) < REACH * REACH && !SpellTargeting.isUnyielding(touched)
                    && (brew != Brew.CALMWATER_PHILTRE || touched instanceof MobEntity)) {
                brew.effects(touched).forEach(effect -> touched.addStatusEffect(effect, getOwner()));
            }
        }
    }
}
