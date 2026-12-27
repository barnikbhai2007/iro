package com.wizardingcraft.entity.creature;

import com.wizardingcraft.item.artifact.FogweaveMantleItem;
import com.wizardingcraft.light.Lamps;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.FlyGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/** A pewter candle snuffer that hunts without a hand. Lights go out where it passes, and people grow cold. */
public class SnufferEntity extends HostileEntity {
    public static final double CHILL_REACH = 8.0;
    private static final double PUTS_OUT_REACH = 3.0;
    private static final int SMELLS_LAMPS = 9;
    private static final int LOOKS_FOR_LAMPS = 30;

    private static final int CHILL_TICKS = 20;
    private static final int DRAIN_TICKS = 40;
    private static final int DARKNESS_TICKS = 70;
    /** 40 of them thaw again before the next chill. */
    private static final int FROST_PER_CHILL = 64;
    private static final int MOST_FROST = 138;

    private static final byte FED = 101;
    private static final int FED_TICKS = 24;
    private static final int WARM = 0xFFC04A;
    private static final int COLD = 0x8DE4F6;

    private static final SoundMix SNUFF = SoundMix.of(SoundEvents.BLOCK_CANDLE_EXTINGUISH, 1.6F, 0.6F)
            .and(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.35F, 0.7F)
            .and(SoundEvents.BLOCK_BELL_RESONATE, 0.35F, 0.6F);
    private static final SoundMix SIP = SoundMix.of(SoundEvents.PARTICLE_SOUL_ESCAPE.value(), 1.4F, 0.6F)
            .and(SoundEvents.BLOCK_SOUL_SAND_BREAK, 0.4F, 0.5F)
            .and(SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 0.4F, 0.7F);
    private static final SoundMix DEFLECT = SoundMix.of(SoundEvents.BLOCK_BELL_USE, 0.7F, 1.8F)
            .and(SoundEvents.ITEM_TRIDENT_HIT_GROUND, 0.8F, 1.3F);

    /** On the client, when it last put something out. */
    private int fedAt = -FED_TICKS;

    public SnufferEntity(EntityType<? extends SnufferEntity> type, World world) {
        super(type, world);
        moveControl = new FlightMoveControl(this, 20, true);
        setNoGravity(true);
        experiencePoints = 12;
    }

    public static DefaultAttributeContainer.Builder createSnufferAttributes() {
        return createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0).add(EntityAttributes.GENERIC_FLYING_SPEED, 0.16)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.16).add(EntityAttributes.GENERIC_ARMOR, 4.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new PutOutLampGoal());
        goalSelector.add(2, new CloseInGoal());
        goalSelector.add(5, new FlyGoal(this, 0.75));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 14.0F));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        BirdNavigation navigation = new BirdNavigation(this, world);
        navigation.setCanPathThroughDoors(true);
        navigation.setCanSwim(true);
        return navigation;
    }

    /** It drifts the same way in the air and close to the ground. */
    @Override
    public void travel(Vec3d input) {
        if (isLogicalSideForUpdatingMovement()) {
            updateVelocity(getMovementSpeed(), input);
            move(MovementType.SELF, getVelocity());
            setVelocity(getVelocity().multiply(0.88));
        }
        updateLimbs(false);
    }

    @Override
    protected void fall(double heightDifference, boolean onGround, BlockState state, BlockPos landedPosition) {
        fallDistance = 0.0F;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        ServerWorld world = (ServerWorld) getWorld();
        if (age % 5 == 0) {
            BlockPos.findClosest(getBlockPos().up(), (int) PUTS_OUT_REACH, 2, pos -> Lamps.burns(world.getBlockState(pos))).ifPresent(pos -> snuff(world, pos.toImmutable()));
        }
        if (age % CHILL_TICKS == 0) {
            for (ServerPlayerEntity player : world.getPlayers(player -> isWithinChill(player) && player.isAlive())) {
                chill(world, player);
            }
        }
    }

    private boolean isWithinChill(PlayerEntity player) {
        return !player.isCreative() && !player.isSpectator() && player.squaredDistanceTo(this) < CHILL_REACH * CHILL_REACH && !FogweaveMantleItem.hides(player);
    }

    private void chill(ServerWorld world, ServerPlayerEntity player) {
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, DARKNESS_TICKS), this);
        if (player.canFreeze()) {
            player.setFrozenTicks(Math.max(player.getFrozenTicks(), Math.min(MOST_FROST, player.getFrozenTicks() + FROST_PER_CHILL)));
        }
        if (age % DRAIN_TICKS == 0 && player.damage(ModDamageTypes.source(ModDamageTypes.CHILL, this, this), 1.0F)) {
            heal(1.0F);
            SIP.playOn(player);
            Vec3d chest = player.getPos().add(0.0, 1.1, 0.0);
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SPARKS, chest).target(VfxPoint.on(this, 1.6))
                    .colors(COLD, 0xFFFFFF).intensity(9.0F).ticks(14).build());
            world.sendEntityStatus(this, FED);
        }
    }

    private void snuff(ServerWorld world, BlockPos pos) {
        Vec3d flame = Lamps.flameOf(world, pos);
        if (!Lamps.putOut(world, pos)) {
            return;
        }
        SNUFF.playAt(world, flame);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SPARKS, flame).target(VfxPoint.on(this, 1.6)).colors(WARM, COLD).intensity(16.0F).ticks(16).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.MIST, flame).colors(0x5A527C, 0xA39BC0).intensity(0.5F).ticks(24).build());
        world.sendEntityStatus(this, FED);
    }

    @Override
    public void handleStatus(byte status) {
        if (status == FED) {
            fedAt = age;
        } else {
            super.handleStatus(status);
        }
    }

    /** From 1, when it has just put something out, to 0. */
    public float fed(float tickDelta) {
        return MathHelper.clamp(1.0F - (age + tickDelta - fedAt) / FED_TICKS, 0.0F, 1.0F);
    }

    /** Arrows ring off a bell. */
    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.getSource() instanceof PersistentProjectileEntity) {
            if (!getWorld().isClient) {
                DEFLECT.playOn(this);
                SpellVfx.broadcast((ServerWorld) getWorld(), SpellVfxPayload.builder(VfxType.SPARKS, source.getSource().getPos())
                        .target(source.getSource().getPos().subtract(source.getSource().getVelocity())).colors(0xFFFFFF, 0xB8C5DA).intensity(8.0F).ticks(8).build());
            }
            return false;
        }
        return super.damage(source, amount);
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean isPushedByFluids() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BLOCK_BELL_RESONATE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLOCK_BELL_USE;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_ALLAY_DEATH;
    }

    @Override
    public float getSoundPitch() {
        return 0.5F + 0.15F * random.nextFloat();
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    /** Drifts around whoever it is after, always a little out of reach. */
    private final class CloseInGoal extends Goal {
        private static final double DISTANCE = 2.6;
        private float around;
        private int next;

        private CloseInGoal() {
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity prey = getTarget();
            return prey != null && prey.isAlive();
        }

        @Override
        public void start() {
            LivingEntity prey = getTarget();
            around = prey == null ? 0.0F : (float) Math.atan2(getZ() - prey.getZ(), getX() - prey.getX());
            next = 0;
        }

        @Override
        public void stop() {
            navigation.stop();
        }

        @Override
        public void tick() {
            LivingEntity prey = getTarget();
            if (prey == null) {
                return;
            }
            getLookControl().lookAt(prey, 30.0F, 40.0F);
            if (--next <= 0) {
                next = getTickCount(10);
                around += 0.55F;
                navigation.startMovingTo(prey.getX() + DISTANCE * MathHelper.cos(around), prey.getY() + 0.5, prey.getZ() + DISTANCE * MathHelper.sin(around), 1.0);
            }
        }
    }

    /** A lamp in the neighbourhood is harder to resist than prey that is far away. */
    private final class PutOutLampGoal extends Goal {
        private @Nullable BlockPos lamp;
        private int patience;

        private PutOutLampGoal() {
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity prey = getTarget();
            if (random.nextInt(toGoalTicks(LOOKS_FOR_LAMPS)) != 0 || prey != null && prey.squaredDistanceTo(SnufferEntity.this) < CHILL_REACH * CHILL_REACH) {
                return false;
            }
            lamp = BlockPos.findClosest(getBlockPos(), SMELLS_LAMPS, 5, pos -> Lamps.burns(getWorld().getBlockState(pos))).map(BlockPos::toImmutable).orElse(null);
            return lamp != null;
        }

        @Override
        public void start() {
            patience = toGoalTicks(120);
            if (lamp != null) {
                navigation.startMovingTo(lamp.getX() + 0.5, lamp.getY() - 0.5, lamp.getZ() + 0.5, 0.9);
            }
        }

        @Override
        public boolean shouldContinue() {
            return lamp != null && --patience > 0 && !navigation.isIdle() && Lamps.burns(getWorld().getBlockState(lamp));
        }

        @Override
        public void tick() {
            if (lamp != null) {
                getLookControl().lookAt(lamp.toCenterPos());
            }
        }

        @Override
        public void stop() {
            navigation.stop();
        }
    }
}
