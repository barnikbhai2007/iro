package com.wizardingcraft.entity.spell;

import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.spell.BoltFlight;
import com.wizardingcraft.spell.BoltImpact;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellEffects;
import com.wizardingcraft.spell.SpellTarget;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.clash.SpellClashes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * A spell on its way. It flies at the point the caster aimed at until it meets something, a ward can send
 * it back, and one that meets another head on may lock with it in a clash. It has no model:
 * {@code BoltFx} draws it on the client, from the wand tip on.
 */
public class SpellBoltEntity extends ProjectileEntity {
    private static final TrackedData<String> SPELL = DataTracker.registerData(SpellBoltEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Float> BRILLIANCE = DataTracker.registerData(SpellBoltEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> TILT = DataTracker.registerData(SpellBoltEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Boolean> PRACTICE = DataTracker.registerData(SpellBoltEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private static final double STING_SHOVE = 0.35;
    private static final SoundMix STING = SoundMix.of(SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 0.8F, 1.3F)
            .and(SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, 0.8F, 1.2F);

    private float power = 1.0F;
    private @Nullable Vec3d landedAt;

    public SpellBoltEntity(EntityType<? extends SpellBoltEntity> type, World world) {
        super(type, world);
        setNoGravity(true);
    }

    /** @param speed blocks per tick, before the wand has its say */
    public static SpellBoltEntity shoot(SpellCastContext cast, double speed) {
        return shoot(cast, cast.aim(), speed, 0.0F);
    }

    /** @param tilt how far it leans over to one side, in radians, for bolts that are not round */
    public static SpellBoltEntity shoot(SpellCastContext cast, Vec3d direction, double speed, float tilt) {
        SpellBoltEntity bolt = new SpellBoltEntity(ModEntities.SPELL_BOLT, cast.world());
        bolt.power = cast.power();
        bolt.dataTracker.set(BRILLIANCE, cast.brilliance());
        bolt.dataTracker.set(TILT, tilt);
        bolt.launch(cast.caster(), cast.spell(), cast.from(), direction.multiply(speed * cast.velocity()));
        return bolt;
    }

    /** One that looks like the real thing but only pushes a little. */
    public static SpellBoltEntity shootForPractice(LivingEntity caster, SpellDefinition spell, Vec3d from, Vec3d velocity) {
        SpellBoltEntity bolt = new SpellBoltEntity(ModEntities.SPELL_BOLT, caster.getWorld());
        bolt.dataTracker.set(PRACTICE, true);
        bolt.launch(caster, spell, from, velocity);
        return bolt;
    }

    /** For casters who are not players. @param power multiplies what it does on impact */
    public static SpellBoltEntity shootFor(LivingEntity caster, SpellDefinition spell, Vec3d from, Vec3d velocity, float power) {
        SpellBoltEntity bolt = new SpellBoltEntity(ModEntities.SPELL_BOLT, caster.getWorld());
        bolt.power = power;
        bolt.launch(caster, spell, from, velocity);
        return bolt;
    }

    private void launch(LivingEntity caster, SpellDefinition spell, Vec3d from, Vec3d velocity) {
        setOwner(caster);
        dataTracker.set(SPELL, spell.id().toString());
        refreshPositionAndAngles(from.x, from.y, from.z, caster.getYaw(), caster.getPitch());
        setVelocity(velocity);
        velocityDirty = true;
        getWorld().spawnEntity(this);
        SpellClashes.watch(this);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(SPELL, SpellCatalog.UNHAND.id().toString());
        builder.add(BRILLIANCE, 1.0F);
        builder.add(TILT, 0.0F);
        builder.add(PRACTICE, false);
    }

    public SpellDefinition spell() {
        return SpellCatalog.find(Identifier.of(dataTracker.get(SPELL))).orElse(SpellCatalog.UNHAND);
    }

    public float brilliance() {
        return dataTracker.get(BRILLIANCE);
    }

    public float tilt() {
        return dataTracker.get(TILT);
    }

    public boolean isPractice() {
        return dataTracker.get(PRACTICE);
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
        BoltFlight flight = impact().flight();
        if (!getWorld().isClient && age > flight.lifetime()) {
            discard();
            return;
        }
        HitResult hit = findHit(flight.width());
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
        Vec3d from = getPos();
        setPosition(from.add(getVelocity()));
        checkBlockCollision();
        if (!getWorld().isClient && !isPractice() && impact() instanceof BoltImpact.Trailing trailing) {
            trailing.pass(this, from, getPos());
        }
        setVelocity(getVelocity().add(0.0, -flight.gravity(), 0.0));
    }

    private HitResult findHit(float width) {
        Vec3d from = getPos();
        HitResult wall = getWorld().raycast(new RaycastContext(from, from.add(getVelocity()),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
        EntityHitResult body = ProjectileUtil.getEntityCollision(getWorld(), this, from, wall.getPos(),
                getBoundingBox().stretch(getVelocity()).expand(1.0 + width), this::canHit, width);
        return body != null ? body : wall;
    }

    private void land(HitResult hit) {
        landedAt = spotOf(hit);
        setPosition(landedAt);
    }

    /** An entity hit only says who was hit. The spot is where the path comes closest to their middle. */
    private Vec3d spotOf(HitResult hit) {
        if (!(hit instanceof EntityHitResult entityHit)) {
            return hit.getPos();
        }
        Entity struck = entityHit.getEntity();
        Vec3d way = getVelocity().normalize();
        double along = struck.getBoundingBox().getCenter().subtract(getPos()).dotProduct(way) - struck.getWidth() * 0.5;
        return getPos().add(way.multiply(Math.max(0.0, along)));
    }

    /**
     * Flies on to the first thing in its way, within this many ticks, and says where that is. A client asks once
     * the server, which is a little ahead of it, has taken the bolt out of the world.
     */
    public Vec3d flyOut(int ticks) {
        for (int i = 0; i < ticks; i++) {
            HitResult hit = findHit(impact().flight().width());
            if (hit.getType() != HitResult.Type.MISS) {
                return spotOf(hit);
            }
            setPosition(getPos().add(getVelocity()));
        }
        return getPos();
    }

    @Override
    protected boolean canHit(Entity entity) {
        return super.canHit(entity) && (isPractice() ? entity != getOwner() && !entity.isSpectator() : SpellTargeting.canHarm(getOwner(), entity));
    }

    @Override
    protected void onEntityHit(EntityHitResult hit) {
        super.onEntityHit(hit);
        SpellTarget.tell(hit.getEntity(), spell(), getOwner());
        if (isPractice()) {
            sting(hit.getEntity());
        } else {
            impact().strike(this, hit.getEntity());
        }
        discard();
    }

    @Override
    protected void onBlockHit(BlockHitResult hit) {
        super.onBlockHit(hit);
        if (isPractice()) {
            BoltImpact.burst(this, BoltImpact.beside(hit, 0.15), 0.55F);
        } else {
            impact().splash(this, hit);
        }
        discard();
    }

    /** Reaches somebody after all, once it has won a clash. By then it is no longer in the world. */
    public void breakThrough(LivingEntity loser) {
        Vec3d middle = loser.getBoundingBox().getCenter();
        setVelocity(getOwner() == null ? getVelocity() : middle.subtract(getOwner().getEyePos()).normalize());
        setPosition(middle);
        if (canHit(loser)) {
            onEntityHit(new EntityHitResult(loser));
        }
    }

    private void sting(Entity target) {
        Vec3d middle = target.getBoundingBox().getCenter();
        BoltImpact.burst(this, middle, 0.8F);
        STING.playAt(getWorld(), middle);
        if (target instanceof LivingEntity living) {
            Vec3d flight = getVelocity().normalize();
            living.takeKnockback(STING_SHOVE, -flight.x, -flight.z);
            living.velocityModified = true;
        }
    }

    private BoltImpact impact() {
        return SpellEffects.impactOf(spell());
    }

    @Override
    public boolean shouldSave() {
        return false;
    }
}
