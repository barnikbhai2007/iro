package com.wizardingcraft.entity.creature;

import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellDuelist;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import com.wizardingcraft.spell.clash.SpellClashes;
import com.wizardingcraft.spell.effect.FogstepSpell;
import com.wizardingcraft.spell.effect.MirrorwardSpell;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Somebody who once lured ships onto rocks, and now duels with a false light for a face. It steps through fog,
 * raises a ward, and answers bolts with bolts, so that one player alone can have a clash of spells.
 */
public class WreckerEntity extends HostileEntity implements SpellDuelist {
    /** What it is doing with its wand. */
    public enum Stance { CALM, AIMS, GATHERS, GUARDS }

    private static final TrackedData<Byte> STANCE = DataTracker.registerData(WreckerEntity.class, TrackedDataHandlerRegistry.BYTE);

    private static final double WAND_HEIGHT = 1.42;
    private static final double WAND_AHEAD = 1.0;
    private static final double WAND_ASIDE = 0.34;

    private static final double KEEPS_AWAY = 6.5;
    private static final double KEEPS_NEAR = 12.0;
    private static final double TOO_CLOSE = 3.6;
    private static final double SIGHT = 32.0;

    private static final int AIM_TICKS = 11;
    private static final int BOLT_REST = 34;
    private static final double BOLT_SPEED = 1.9;
    private static final float BOLT_POWER = 0.8F;
    private static final int ANSWER_REST = 26;
    private static final float ANSWERS = 0.6F;

    /** Plenty of time to get behind something, to raise a ward or to shoot back. */
    private static final int GATHER_TICKS = 46;
    private static final int FIRST_LANCE = 130;
    private static final int LANCE_REST = 200;
    private static final double LANCE_SPEED = 3.0;

    private static final int GUARD_TICKS = 34;
    private static final int GUARD_REST = 90;
    private static final double GUARD_SEARCH = 5.0;

    private static final int STEP_REST = 70;
    private static final int STEP_REST_WHEN_HURT = 34;
    private static final double SHORTEST_STEP = 6.0;
    private static final double LONGEST_STEP = 13.0;

    private static final float CLASH_PUSHES = 5.5F;

    private static final SoundMix AIM = SoundMix.of(SoundEvents.BLOCK_LANTERN_HIT, 1.0F, 0.6F).and(SoundEvents.ENTITY_BREEZE_INHALE, 0.6F, 0.7F);
    private static final SoundMix SHOOT = SoundMix.of(SoundEvents.ENTITY_BREEZE_SHOOT, 0.8F, 0.7F).and(SoundEvents.BLOCK_BELL_RESONATE, 0.7F, 1.4F)
            .and(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 0.9F, 0.6F);
    private static final SoundMix GATHER = SoundMix.of(SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, 1.2F, 1.1F).and(SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.4F, 0.5F)
            .and(SoundEvents.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 1.0F, 0.6F);
    private static final SoundMix LANCE = SoundMix.of(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.6F, 1.4F).and(SoundEvents.ENTITY_WITHER_SHOOT, 0.7F, 0.6F);
    private static final SoundMix GUARD = SoundMix.of(SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, 1.0F, 0.6F).and(SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.5F, 1.6F);

    private final ServerBossBar bossBar = new ServerBossBar(getDisplayName(), BossBar.Color.YELLOW, BossBar.Style.NOTCHED_10);

    private int stanceTicks;
    private int boltRest = BOLT_REST;
    private int lanceRest = FIRST_LANCE;
    private int guardRest;
    private int stepRest;
    private int answerRest;

    public WreckerEntity(EntityType<? extends WreckerEntity> type, World world) {
        super(type, world);
        experiencePoints = 60;
    }

    public static DefaultAttributeContainer.Builder createWreckerAttributes() {
        return createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 130.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_ARMOR, 6.0).add(EntityAttributes.GENERIC_FOLLOW_RANGE, SIGHT)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.5).add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new DuelGoal());
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.6));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 16.0F));
        goalSelector.add(7, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(STANCE, (byte) Stance.CALM.ordinal());
    }

    public Stance stance() {
        return Stance.values()[MathHelper.clamp(dataTracker.get(STANCE), 0, Stance.values().length - 1)];
    }

    private void take(Stance stance) {
        dataTracker.set(STANCE, (byte) stance.ordinal());
        stanceTicks = 0;
    }

    // Duels.

    @Override
    public Vec3d spellSource(float tickDelta) {
        float turn = MathHelper.lerpAngleDegrees(tickDelta, prevBodyYaw, bodyYaw) * MathHelper.RADIANS_PER_DEGREE;
        Vec3d ahead = new Vec3d(-MathHelper.sin(turn), 0.0, MathHelper.cos(turn));
        Vec3d right = new Vec3d(-ahead.z, 0.0, ahead.x);
        return getLerpedPos(tickDelta).add(ahead.multiply(WAND_AHEAD * getScale())).add(right.multiply(WAND_ASIDE * getScale())).add(0.0, WAND_HEIGHT * getScale(), 0.0);
    }

    @Override
    public float clashPushes() {
        return CLASH_PUSHES;
    }

    /** A bolt is coming. It shoots back, which locks both in a clash, or it raises its ward, or it is too slow. */
    @Override
    public void faceBolt(SpellBoltEntity bolt) {
        if (stance() == Stance.GUARDS || SpellClashes.isClashing(this) || isDead()) {
            return;
        }
        if (bolt.getOwner() instanceof LivingEntity shooter && getTarget() == null && canTarget(shooter)) {
            setTarget(shooter);
        }
        if (answerRest == 0 && random.nextFloat() < ANSWERS) {
            answerRest = ANSWER_REST;
            boltRest = Math.max(boltRest, BOLT_REST / 2);
            turnTo(bolt.getPos());
            shoot(bolt.spell() == SpellCatalog.BELLSTRIKE ? SpellCatalog.UNHAND : SpellCatalog.BELLSTRIKE, bolt.getPos(), BOLT_SPEED, BOLT_POWER);
            take(Stance.CALM);
        } else if (guardRest == 0) {
            raiseGuard();
        }
    }

    private void raiseGuard() {
        guardRest = GUARD_REST;
        GUARD.playOn(this);
        take(Stance.GUARDS);
    }

    private void turnTo(Vec3d at) {
        float yaw = (float) Math.toDegrees(Math.atan2(getX() - at.x, at.z - getZ()));
        setYaw(yaw);
        setBodyYaw(yaw);
        setHeadYaw(yaw);
    }

    private void shoot(SpellDefinition spell, Vec3d at, double speed, float power) {
        Vec3d from = spellSource(1.0F);
        SpellBoltEntity.shootFor(this, spell, from, at.subtract(from).normalize().multiply(speed), power);
        SHOOT.playAt(getWorld(), from);
    }

    private static Vec3d chestOf(LivingEntity prey) {
        return prey.getPos().add(0.0, prey.getHeight() * 0.62, 0.0);
    }

    // Its ward.

    private void guard(ServerWorld world) {
        Vec3d normal = getRotationVec(1.0F);
        Vec3d middle = getEyePos().add(normal.multiply(1.5));
        for (ProjectileEntity projectile : world.getEntitiesByClass(ProjectileEntity.class, new Box(middle, middle).expand(GUARD_SEARCH), Entity::isAlive)) {
            if (projectile.getOwner() != this && MirrorwardSpell.meets(projectile, middle, normal)) {
                MirrorwardSpell.sendBack(this, projectile, middle, normal);
            }
        }
        if (stanceTicks % 8 == 1) {
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.PANE, VfxPoint.on(this, getStandingEyeHeight())).target(middle)
                    .colorsOf(SpellCatalog.MIRRORWARD).effectId(SpellVfx.lastingId(this, VfxType.PANE)).intensity(1.0F).ticks(14).build());
        }
    }

    private boolean isBehindGuard(DamageSource source) {
        Vec3d from = source.getPosition();
        return stance() == Stance.GUARDS && from != null && !source.isIn(DamageTypeTags.BYPASSES_SHIELD)
                && from.subtract(getEyePos()).normalize().dotProduct(getRotationVec(1.0F)) > 0.25;
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (getWorld().isClient || isInvulnerableTo(source)) {
            return super.damage(source, amount);
        }
        if (isBehindGuard(source)) {
            MirrorwardSpell.ring((ServerWorld) getWorld(), getEyePos().add(getRotationVec(1.0F)), getRotationVec(1.0F));
            return false;
        }
        boolean hurt = super.damage(source, amount);
        if (hurt && isAlive() && source.getAttacker() != null && stance() != Stance.GATHERS) {
            stepRest = Math.min(stepRest, STEP_REST_WHEN_HURT);
            if (source.getAttacker().squaredDistanceTo(this) < TOO_CLOSE * TOO_CLOSE && random.nextFloat() < 0.55F) {
                stepRest = 0;
            }
        }
        return hurt;
    }

    // Fog.

    /** Steps through fog to a place beside or behind whoever it fights. */
    private boolean stepAway(LivingEntity prey) {
        ServerWorld world = (ServerWorld) getWorld();
        for (int attempt = 0; attempt < 10; attempt++) {
            float around = random.nextFloat() * MathHelper.TAU;
            double distance = MathHelper.lerp(random.nextDouble(), SHORTEST_STEP, LONGEST_STEP);
            Vec3d above = prey.getPos().add(distance * MathHelper.cos(around), 3.0, distance * MathHelper.sin(around));
            Vec3d spot = FogstepSpell.findFooting(this, above, new Vec3d(0.0, -1.0, 0.0), 3.0);
            if (spot == null || Math.abs(spot.y - prey.getY()) > 5.0) {
                continue;
            }
            Vec3d start = getPos();
            requestTeleport(spot.x, spot.y, spot.z);
            if (!getVisibilityCache().canSee(prey) && attempt < 8) {
                requestTeleport(start.x, start.y, start.z);
                continue;
            }
            setVelocity(Vec3d.ZERO);
            turnTo(prey.getPos());
            navigation.stop();
            FogstepSpell.showStep(world, this, start, spot);
            stepRest = STEP_REST;
            return true;
        }
        return false;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        stanceTicks++;
        boltRest = Math.max(0, boltRest - 1);
        lanceRest = Math.max(0, lanceRest - 1);
        guardRest = Math.max(0, guardRest - 1);
        stepRest = Math.max(0, stepRest - 1);
        answerRest = Math.max(0, answerRest - 1);
        bossBar.setPercent(getHealth() / getMaxHealth());
        if (stance() == Stance.GUARDS) {
            guard((ServerWorld) getWorld());
            if (stanceTicks > GUARD_TICKS) {
                take(Stance.CALM);
            }
        } else if (getTarget() == null && stance() != Stance.CALM) {
            take(Stance.CALM);
        }
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Text name) {
        super.setCustomName(name);
        bossBar.setName(getDisplayName());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (hasCustomName()) {
            bossBar.setName(getDisplayName());
        }
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_ILLUSIONER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLOCK_LANTERN_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_ILLUSIONER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.BLOCK_MUD_STEP, 0.25F, 0.8F);
    }

    @Override
    public float getSoundPitch() {
        return 0.55F + 0.12F * random.nextFloat();
    }

    /** Circles at a distance, and shoots whenever it can. */
    private final class DuelGoal extends Goal {
        private int side = 1;
        private int sideTicks;

        private DuelGoal() {
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity prey = getTarget();
            return prey != null && prey.isAlive();
        }

        @Override
        public void stop() {
            navigation.stop();
            getMoveControl().strafeTo(0.0F, 0.0F);
            take(Stance.CALM);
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
            boolean sees = getVisibilityCache().canSee(prey);
            double distance = distanceTo(prey);
            getLookControl().lookAt(prey, 40.0F, 60.0F);
            if (SpellClashes.isClashing(WreckerEntity.this)) {
                standAndFace(prey);
                return;
            }
            if (stepRest == 0 && stance() != Stance.GATHERS && (distance < TOO_CLOSE || !sees && distance > KEEPS_NEAR) && stepAway(prey)) {
                return;
            }
            switch (stance()) {
                case CALM -> {
                    keepDistance(prey, distance, sees);
                    if (sees && lanceRest == 0 && distance > TOO_CLOSE + 1.0) {
                        gather(prey);
                    } else if (sees && boltRest == 0) {
                        take(Stance.AIMS);
                        AIM.playOn(WreckerEntity.this);
                    }
                }
                case AIMS -> {
                    keepDistance(prey, distance, sees);
                    if (stanceTicks >= AIM_TICKS) {
                        double ticks = distance / BOLT_SPEED;
                        shoot(SpellCatalog.BELLSTRIKE, chestOf(prey).add(prey.getVelocity().multiply(1.0, 0.0, 1.0).multiply(ticks * 0.5)), BOLT_SPEED, BOLT_POWER);
                        boltRest = BOLT_REST + random.nextInt(16);
                        take(Stance.CALM);
                    }
                }
                case GATHERS -> {
                    standAndFace(prey);
                    if (stanceTicks >= GATHER_TICKS) {
                        Vec3d from = spellSource(1.0F);
                        SpellBoltEntity.shootFor(WreckerEntity.this, SpellCatalog.ECLIPSE_LANCE, from, chestOf(prey).subtract(from).normalize().multiply(LANCE_SPEED), 1.0F);
                        LANCE.playOn(WreckerEntity.this);
                        lanceRest = LANCE_REST + random.nextInt(80);
                        boltRest = BOLT_REST;
                        take(Stance.CALM);
                    }
                }
                case GUARDS -> standAndFace(prey);
            }
        }

        private void gather(LivingEntity prey) {
            take(Stance.GATHERS);
            GATHER.playOn(WreckerEntity.this);
            ServerWorld world = (ServerWorld) getWorld();
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.ECLIPSE, VfxPoint.wandOf(WreckerEntity.this)).target(chestOf(prey))
                    .colorsOf(SpellCatalog.ECLIPSE_LANCE).intensity(0.55F).ticks(GATHER_TICKS + 3).build());
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.DIM, spellSource(1.0F)).colorsOf(SpellCatalog.ECLIPSE_LANCE).intensity(0.8F).ticks(GATHER_TICKS + 14).build());
        }

        private void standAndFace(LivingEntity prey) {
            navigation.stop();
            getMoveControl().strafeTo(0.0F, 0.0F);
            setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), (float) Math.toDegrees(Math.atan2(getX() - prey.getX(), prey.getZ() - getZ())), 30.0F));
            setBodyYaw(getYaw());
        }

        private void keepDistance(LivingEntity prey, double distance, boolean sees) {
            if (!sees || distance > KEEPS_NEAR) {
                navigation.startMovingTo(prey, 1.1);
                return;
            }
            navigation.stop();
            if (--sideTicks <= 0) {
                sideTicks = 25 + random.nextInt(40);
                side = random.nextBoolean() ? 1 : -1;
            }
            lookAtEntity(prey, 30.0F, 30.0F);
            getMoveControl().strafeTo(distance < KEEPS_AWAY ? -0.7F : 0.15F, 0.55F * side);
        }
    }
}
