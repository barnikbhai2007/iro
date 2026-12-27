package com.wizardingcraft.entity.creature;

import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.projectile.thrown.ThrownEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** A net on its way. Whoever it falls over can still cast, but hardly walk. */
public class NetSnareEntity extends ThrownEntity {
    public static final double GRAVITY = 0.035;
    public static final int NETTED_TICKS = 70;
    private static final float DAMAGE = 2.0F;
    private static final int LONGEST_FLIGHT = 80;
    private static final int CORD = 0x46D2C2;
    private static final int KNOT = 0xF8E3BE;

    private static final SoundMix SNARE = SoundMix.of(SoundEvents.ENTITY_LEASH_KNOT_PLACE, 1.6F, 0.6F).and(SoundEvents.BLOCK_COBWEB_PLACE, 1.4F, 0.7F)
            .and(SoundEvents.ITEM_CROSSBOW_LOADING_END.value(), 0.8F, 0.7F);
    private static final SoundMix MISS = SoundMix.of(SoundEvents.BLOCK_COBWEB_BREAK, 1.0F, 0.8F).and(SoundEvents.ENTITY_LEASH_KNOT_BREAK, 0.8F, 0.8F);

    public NetSnareEntity(EntityType<? extends NetSnareEntity> type, World world) {
        super(type, world);
    }

    public NetSnareEntity(World world, LivingEntity thrower) {
        super(ModEntities.NET_SNARE, thrower, world);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        // Where it comes from and how fast it flies says it all, and the game sends that anyway.
    }

    @Override
    protected double getGravity() {
        return GRAVITY;
    }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient && age > LONGEST_FLIGHT) {
            discard();
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult hit) {
        super.onEntityHit(hit);
        if (!(getWorld() instanceof ServerWorld world)) {
            return;
        }
        Entity caught = hit.getEntity();
        caught.damage(ModDamageTypes.source(ModDamageTypes.BOLT, this, getOwner()), DAMAGE);
        if (caught instanceof LivingEntity living && !SpellTargeting.isUnyielding(living)) {
            living.addStatusEffect(new StatusEffectInstance(ModStatusEffects.NETTED, NETTED_TICKS), getOwner());
            SNARE.playOn(living);
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.NET, VfxPoint.on(living, 0.0)).colors(CORD, KNOT)
                    .effectId(SpellVfx.lastingId(living, VfxType.NET)).intensity(Math.max(living.getWidth(), living.getHeight() * 0.5F)).ticks(NETTED_TICKS).build());
        }
        discard();
    }

    @Override
    protected void onBlockHit(BlockHitResult hit) {
        super.onBlockHit(hit);
        if (getWorld() instanceof ServerWorld world) {
            MISS.playAt(world, hit.getPos());
            Vec3d out = Vec3d.of(hit.getSide().getVector());
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SPARKS, hit.getPos()).target(hit.getPos().add(out)).colors(CORD, KNOT).intensity(9.0F).ticks(10).build());
            discard();
        }
    }
}
