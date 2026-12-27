package com.wizardingcraft.entity.creature;

import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.SoundMix;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.SpiderNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;

/** A spider crab from the Gnarlwood. It throws a knotted net first and comes over afterwards. */
public class NetcasterEntity extends HostileEntity {
    private static final TrackedData<Boolean> CLIMBING = DataTracker.registerData(NetcasterEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private static final byte WINDS_UP = 101;
    /** How long its lights blink before the net flies. */
    public static final int WINDUP_TICKS = 16;
    private static final int THROW_TICKS = 26;
    private static final int REST_TICKS = 90;
    private static final double NEAREST_THROW = 3.5;
    private static final double FARTHEST_THROW = 15.0;
    private static final double THROW_SPEED = 0.95;

    private static final SoundMix WIND_UP = SoundMix.of(SoundEvents.ENTITY_SPIDER_AMBIENT, 1.0F, 1.5F).and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.4F, 1.6F);
    private static final SoundMix CAST = SoundMix.of(SoundEvents.ENTITY_FISHING_BOBBER_THROW, 1.2F, 0.6F).and(SoundEvents.ENTITY_LLAMA_SPIT, 1.0F, 0.7F)
            .and(SoundEvents.ENTITY_LEASH_KNOT_PLACE, 1.2F, 0.7F);

    /** On the client, when it last began to throw. */
    private int thrownAt = -THROW_TICKS;

    public NetcasterEntity(EntityType<? extends NetcasterEntity> type, World world) {
        super(type, world);
        experiencePoints = 10;
    }

    public static DefaultAttributeContainer.Builder createNetcasterAttributes() {
        return createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.29)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0).add(EntityAttributes.GENERIC_ARMOR, 6.0).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 28.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new CastNetGoal());
        goalSelector.add(3, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.7));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 10.0F));
        goalSelector.add(7, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(CLIMBING, false);
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new SpiderNavigation(this, world);
    }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient) {
            dataTracker.set(CLIMBING, horizontalCollision);
        }
    }

    @Override
    public boolean isClimbing() {
        return dataTracker.get(CLIMBING);
    }

    /** It knows its way through webs of every kind. */
    @Override
    public void slowMovement(BlockState state, Vec3d multiplier) {
        if (!state.isOf(Blocks.COBWEB)) {
            super.slowMovement(state, multiplier);
        }
    }

    @Override
    public void handleStatus(byte status) {
        if (status == WINDS_UP) {
            thrownAt = age;
        } else {
            super.handleStatus(status);
        }
    }

    /** From 0, when its lights begin to blink, over {@link #WINDUP_TICKS}, when the net flies, to the end. Negative if it is not throwing. */
    public float throwing(float tickDelta) {
        float ticks = age + tickDelta - thrownAt;
        return ticks < THROW_TICKS ? ticks : -1.0F;
    }

    private void cast(LivingEntity prey) {
        Vec3d from = getPos().add(getRotationVec(1.0F).multiply(1.0, 0.0, 1.0).normalize().multiply(0.9)).add(0.0, 1.0, 0.0);
        Vec3d chest = prey.getPos().add(0.0, prey.getHeight() * 0.6, 0.0);
        double ticks = from.distanceTo(chest) / THROW_SPEED;
        // It leads a little, and throws higher the farther away it is.
        Vec3d at = chest.add(prey.getVelocity().multiply(1.0, 0.0, 1.0).multiply(ticks * 0.6)).add(0.0, 0.5 * NetSnareEntity.GRAVITY * ticks * ticks, 0.0);
        NetSnareEntity net = new NetSnareEntity(getWorld(), this);
        net.setPosition(from);
        net.setVelocity(at.subtract(from).normalize().multiply(THROW_SPEED));
        getWorld().spawnEntity(net);
        CAST.playOn(this);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_SPIDER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_TURTLE_SHAMBLE;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_SPIDER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ENTITY_SPIDER_STEP, 0.25F, 0.7F);
    }

    @Override
    public float getSoundPitch() {
        return 0.6F + 0.2F * random.nextFloat();
    }

    @Override
    public int getMaxHeadRotation() {
        return 40;
    }

    /** Stops, blinks its lights and throws. */
    private final class CastNetGoal extends Goal {
        private int ticks;
        private int restsUntil;

        private CastNetGoal() {
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity prey = getTarget();
            if (prey == null || !prey.isAlive() || age < restsUntil || prey.hasStatusEffect(ModStatusEffects.NETTED)) {
                return false;
            }
            double distance = distanceTo(prey);
            return distance > NEAREST_THROW && distance < FARTHEST_THROW && getVisibilityCache().canSee(prey);
        }

        @Override
        public void start() {
            ticks = 0;
            navigation.stop();
            WIND_UP.playOn(NetcasterEntity.this);
            getWorld().sendEntityStatus(NetcasterEntity.this, WINDS_UP);
        }

        @Override
        public boolean shouldContinue() {
            LivingEntity prey = getTarget();
            return prey != null && prey.isAlive() && ticks < THROW_TICKS;
        }

        @Override
        public boolean shouldRunEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity prey = getTarget();
            if (prey == null) {
                return;
            }
            getLookControl().lookAt(prey, 60.0F, 60.0F);
            setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), (float) Math.toDegrees(Math.atan2(getX() - prey.getX(), prey.getZ() - getZ())), 25.0F));
            if (++ticks == WINDUP_TICKS) {
                cast(prey);
            }
        }

        @Override
        public void stop() {
            restsUntil = age + REST_TICKS + random.nextInt(40);
        }
    }
}
