package com.wizardingcraft.entity.spell;

import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModTags;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellTarget;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Ownable;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A whale made of lamplight. It breaches out of the ground ahead of whoever called it, sails over in one
 * long arc and dives back in. Walls do not stop it, and dark things do not stay in its way.
 *
 * <p>Its path is fixed when it is called, so server and clients move it by themselves.
 */
public class LanternWhaleEntity extends Entity implements Ownable {
    public static final int SWIM_TICKS = 44;
    private static final double LEAST_REACH = 9.0;
    private static final double FULL_REACH = 18.0;
    private static final float LEAST_SIZE = 0.6F;
    /** Blocks ahead of the caster where it comes up. */
    private static final double START_AHEAD = 1.5;
    /** How deep below the ground its middle is when it comes up and when it is gone. */
    private static final double DEPTH = 1.6;
    private static final double RISE = 3.4;
    /** How far the ground may lie above or below the caster's at the other end. */
    private static final double SLOPE = 8.0;

    /** Half as long, high and wide as the space it clears. */
    private static final double WAKE = 2.8;
    private static final float DAMAGE = 30.0F;
    private static final double THROW = 1.15;
    private static final int SLOW_TICKS = 60;
    private static final double COMFORT = 12.0;
    private static final int COMFORT_INTERVAL = 5;
    private static final List<RegistryEntry<StatusEffect>> LIFTED = List.of(StatusEffects.DARKNESS, StatusEffects.BLINDNESS);

    private static final TrackedData<Vector3f> START = DataTracker.registerData(LanternWhaleEntity.class, TrackedDataHandlerRegistry.VECTOR3F);
    private static final TrackedData<Vector3f> END = DataTracker.registerData(LanternWhaleEntity.class, TrackedDataHandlerRegistry.VECTOR3F);
    private static final TrackedData<Float> SIZE = DataTracker.registerData(LanternWhaleEntity.class, TrackedDataHandlerRegistry.FLOAT);

    private static final SoundMix SCATTER = SoundMix.of(SoundEvents.BLOCK_BELL_RESONATE, 0.8F, 1.6F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2F, 0.7F)
            .and(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.7F, 0.8F);
    private static final SoundMix DIVE = SoundMix.of(SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.9F, 0.6F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.6F, 0.6F)
            .and(SoundEvents.ENTITY_DOLPHIN_AMBIENT_WATER, 1.2F, 0.45F);

    private final Set<Entity> met = new HashSet<>();
    private @Nullable LivingEntity caller;
    private float power = 1.0F;

    public LanternWhaleEntity(EntityType<? extends LanternWhaleEntity> type, World world) {
        super(type, world);
        noClip = true;
        setNoGravity(true);
    }

    /** @param charge from 0 to 1. A fuller charge makes a bigger whale that swims further */
    public static LanternWhaleEntity call(SpellCastContext cast, float charge) {
        LivingEntity caller = cast.caster();
        LanternWhaleEntity whale = new LanternWhaleEntity(ModEntities.LANTERN_WHALE, cast.world());
        whale.caller = caller;
        whale.power = cast.power();
        Vec3d way = Vec3d.fromPolar(0.0F, caller.getYaw());
        Vec3d start = caller.getPos().add(way.multiply(START_AHEAD));
        Vec3d end = findGround(caller, start.add(way.multiply(MathHelper.lerp(charge, LEAST_REACH, FULL_REACH))));
        whale.dataTracker.set(START, start.toVector3f());
        whale.dataTracker.set(END, end.toVector3f());
        whale.dataTracker.set(SIZE, MathHelper.lerp(charge, LEAST_SIZE, 1.0F));
        whale.moveAlong(0.0F);
        whale.prevPitch = whale.getPitch();
        whale.prevYaw = whale.getYaw();
        cast.world().spawnEntity(whale);
        return whale;
    }

    private static Vec3d findGround(LivingEntity caller, Vec3d near) {
        BlockHitResult ground = SpellTargeting.findBlock(caller, near.add(0.0, SLOPE, 0.0), near.add(0.0, -SLOPE, 0.0), RaycastContext.FluidHandling.ANY);
        return ground.getType() == HitResult.Type.MISS || ground.isInsideBlock() ? near : ground.getPos();
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(START, new Vector3f());
        builder.add(END, new Vector3f());
        builder.add(SIZE, 1.0F);
    }

    @Override
    public @Nullable Entity getOwner() {
        return caller;
    }

    /** 1 at full charge. */
    public float size() {
        return dataTracker.get(SIZE);
    }

    /** On the ground where it comes up. */
    public Vec3d start() {
        return new Vec3d(dataTracker.get(START));
    }

    /** On the ground where it goes down again. */
    public Vec3d end() {
        return new Vec3d(dataTracker.get(END));
    }

    /** Where its middle is, this many ticks after it was called. */
    public Vec3d pathAt(float ticks) {
        double share = MathHelper.clamp(ticks / SWIM_TICKS, 0.0F, 1.0F);
        double arc = Math.sin(share * Math.PI) * (RISE * size() + DEPTH) - DEPTH;
        return start().lerp(end(), share).add(0.0, arc, 0.0);
    }

    private void moveAlong(float ticks) {
        Vec3d here = pathAt(ticks);
        Vec3d way = pathAt(ticks + 1.0F).subtract(here);
        if (way.lengthSquared() > 1.0E-6) {
            setYaw((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
            setPitch((float) Math.toDegrees(-Math.atan2(way.y, way.horizontalLength())));
        }
        setPosition(here);
    }

    @Override
    public void tick() {
        super.tick();
        if (age >= SWIM_TICKS) {
            if (!getWorld().isClient) {
                discard();
            }
            return;
        }
        moveAlong(age);
        if (getWorld() instanceof ServerWorld world) {
            sweep(world);
            if (age % COMFORT_INTERVAL == 0) {
                comfort(world);
            }
            if (age == SWIM_TICKS - 5) {
                DIVE.playAt(world, end());
            }
        }
    }

    private void sweep(ServerWorld world) {
        double reach = WAKE * size();
        for (LivingEntity creature : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(reach),
                creature -> creature.isAlive() && SpellTargeting.canHarm(caller, creature))) {
            boolean burns = creature.getType().isIn(ModTags.LIGHT_SHY);
            boolean minds = burns || creature.getType().isIn(EntityTypeTags.UNDEAD) || creature instanceof SpellTarget;
            if (minds && met.add(creature)) {
                SpellTarget.tell(creature, SpellCatalog.LANTERN_WHALE, caller);
                if (burns) {
                    creature.damage(ModDamageTypes.source(ModDamageTypes.BOLT, this, caller), DAMAGE * power);
                }
                scatter(world, creature);
            }
        }
    }

    private void scatter(ServerWorld world, LivingEntity creature) {
        Vec3d away = creature.getPos().subtract(getPos()).multiply(1.0, 0.0, 1.0);
        away = (away.lengthSquared() < 1.0E-4 ? Vec3d.ZERO : away.normalize()).add(getRotationVec(1.0F).multiply(0.8, 0.0, 0.8));
        double give = THROW * power * (1.0 - creature.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE))
                * (SpellTargeting.isUnyielding(creature) ? 0.25 : 1.0);
        creature.setVelocity(away.x * give, 0.5 * give, away.z * give);
        creature.velocityModified = true;
        creature.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, SLOW_TICKS, 1), caller);
        if (creature instanceof MobEntity mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        SCATTER.playOn(creature);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, creature.getBoundingBox().getCenter())
                .colorsOf(SpellCatalog.LANTERN_WHALE).intensity(0.9F).ticks(14).build());
    }

    private void comfort(ServerWorld world) {
        for (LivingEntity friend : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(COMFORT),
                creature -> !(creature instanceof Monster) && creature.squaredDistanceTo(this) < COMFORT * COMFORT)) {
            boolean helped = false;
            for (RegistryEntry<StatusEffect> gloom : LIFTED) {
                helped |= friend.removeStatusEffect(gloom);
            }
            if (helped) {
                SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.HELIX, VfxPoint.on(friend, 0.0))
                        .colorsOf(SpellCatalog.LANTERN_WHALE).intensity(friend.getWidth() * 0.5F + 0.4F).ticks(24).build());
            }
        }
    }

    @Override
    public boolean shouldSave() {
        return false;
    }

    /** It is much bigger than the little box in its middle. */
    @Override
    public boolean shouldRender(double distance) {
        return distance < 96.0 * 96.0;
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
