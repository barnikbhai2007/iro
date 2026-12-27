package com.wizardingcraft.entity.spell;

import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.spell.BoltImpact;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellEffects;
import com.wizardingcraft.spell.SpellTargeting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * A spell on its way. It flies straight at the point the caster aimed at until it meets something, and
 * a ward can send it back. It has no model: {@code BoltFx} draws it on the client, from the wand tip on.
 */
public class SpellBoltEntity extends ProjectileEntity {
    private static final int LIFETIME = 24;
    private static final TrackedData<String> SPELL = DataTracker.registerData(SpellBoltEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Float> BRILLIANCE = DataTracker.registerData(SpellBoltEntity.class, TrackedDataHandlerRegistry.FLOAT);

    private float power = 1.0F;
    private @Nullable Vec3d landedAt;

    public SpellBoltEntity(EntityType<? extends SpellBoltEntity> type, World world) {
        super(type, world);
        setNoGravity(true);
    }

    /** @param speed blocks per tick, before the wand has its say */
    public static SpellBoltEntity shoot(SpellCastContext cast, double speed) {
        ServerWorld world = cast.world();
        SpellBoltEntity bolt = new SpellBoltEntity(ModEntities.SPELL_BOLT, world);
        bolt.launch(cast.caster(), cast.spell(), cast.from(), cast.aim().multiply(speed * cast.velocity()), cast.power(), cast.brilliance());
        world.spawnEntity(bolt);
        return bolt;
    }

    private void launch(Entity caster, SpellDefinition spell, Vec3d from, Vec3d velocity, float power, float brilliance) {
        setOwner(caster);
        this.power = power;
        dataTracker.set(SPELL, spell.id().toString());
        dataTracker.set(BRILLIANCE, brilliance);
        refreshPositionAndAngles(from.x, from.y, from.z, caster.getYaw(), caster.getPitch());
        setVelocity(velocity);
        velocityDirty = true;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(SPELL, SpellCatalog.UNHAND.id().toString());
        builder.add(BRILLIANCE, 1.0F);
    }

    public SpellDefinition spell() {
        return SpellCatalog.find(Identifier.of(dataTracker.get(SPELL))).orElse(SpellCatalog.UNHAND);
    }

    public float brilliance() {
        return dataTracker.get(BRILLIANCE);
    }

    /** Multiplies what it does on impact. */
    public float power() {
        return power;
    }

    /** On the client, where it struck something, or null while it is flying. */
    public @Nullable Vec3d landedAt() {
        return landedAt;
    }

    @Override
    public void tick() {
        super.tick();
        if (landedAt != null) {
            // The client saw it land first. The server will take it away in a moment.
            setVelocity(Vec3d.ZERO);
            return;
        }
        if (!getWorld().isClient && age > LIFETIME) {
            discard();
            return;
        }
        HitResult hit = ProjectileUtil.getCollision(this, this::canHit);
        if (hit.getType() != HitResult.Type.MISS) {
            if (getWorld().isClient) {
                land(hit);
                return;
            }
            hitOrDeflect(hit);
            if (isRemoved()) {
                return;
            }
        }
        setPosition(getPos().add(getVelocity()));
        checkBlockCollision();
    }

    private void land(HitResult hit) {
        Vec3d flight = getVelocity();
        // An entity hit only says who was hit. The spot is where the path comes closest to their middle.
        Vec3d spot = hit instanceof EntityHitResult entityHit
                ? getPos().add(flight.normalize().multiply(Math.max(0.0,
                        entityHit.getEntity().getBoundingBox().getCenter().subtract(getPos()).dotProduct(flight.normalize()) - entityHit.getEntity().getWidth() * 0.5)))
                : hit.getPos();
        landedAt = spot;
        setPosition(spot);
    }

    @Override
    protected boolean canHit(Entity entity) {
        return super.canHit(entity) && SpellTargeting.canHarm(getOwner(), entity);
    }

    @Override
    protected void onEntityHit(EntityHitResult hit) {
        super.onEntityHit(hit);
        impact().strike(this, hit.getEntity());
        discard();
    }

    @Override
    protected void onBlockHit(BlockHitResult hit) {
        super.onBlockHit(hit);
        impact().splash(this, hit);
        discard();
    }

    private BoltImpact impact() {
        return SpellEffects.impactOf(spell());
    }

    @Override
    public boolean shouldSave() {
        return false;
    }
}
