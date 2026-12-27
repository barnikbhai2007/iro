package com.wizardingcraft.entity.creature;

import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.JumpingMount;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.goal.AnimalMateGoal;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.entity.ai.goal.FollowParentGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * A cliff ram with the wings of a gull. It makes up its own mind about people: offer it heather, then stand
 * still while it walks around you. Afterwards it runs like a horse, leaps, and glides on its wings.
 */
public class GalehornEntity extends TameableEntity implements JumpingMount {
    /** How long it takes a look at somebody. */
    public static final int COURTSHIP_TICKS = 60;
    private static final double COURTSHIP_CIRCLE = 3.4;
    /** Whoever moves farther than this has moved. */
    private static final double FIDGET = 0.6;
    private static final float HEATHER_HEALS = 6.0F;

    private static final byte BOWS = 101;
    private static final int BOW_TICKS = 34;
    private static final byte BEATS_WINGS = 102;

    private static final double RUN_FACTOR = 1.0;
    private static final double LOWEST_LEAP = 0.55;
    private static final double LEAP_RANGE = 0.5;
    private static final double WINGBEAT = 0.5;
    private static final int WINGBEATS = 6;
    private static final int WINGBEAT_REST = 12;

    /** Gliding, in blocks per tick. */
    private static final double SINK = 0.075;
    private static final double CRUISE = 0.62;
    private static final double DIVE = 1.25;
    private static final double SLOWEST = 0.34;
    private static final int GLIDES_AFTER = 4;

    private static final int LILAC = 0xD69BFF;
    private static final int GOLD = 0xFFD98A;

    private static final SoundMix GREET = SoundMix.of(SoundEvents.ENTITY_GOAT_AMBIENT, 1.0F, 0.8F).and(SoundEvents.ENTITY_HORSE_BREATHE, 1.0F, 0.8F);
    private static final SoundMix TRUST = SoundMix.of(SoundEvents.ENTITY_GOAT_AMBIENT, 1.1F, 0.65F).and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.4F, 1.0F)
            .and(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.5F, 1.4F);
    private static final SoundMix SHY = SoundMix.of(SoundEvents.ENTITY_GOAT_SCREAMING_PREPARE_RAM, 0.7F, 1.2F).and(SoundEvents.ENTITY_HORSE_ANGRY, 0.5F, 1.4F);
    private static final SoundMix BEAT = SoundMix.of(SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 0.5F, 1.5F).and(SoundEvents.ENTITY_PHANTOM_FLAP, 0.9F, 0.8F);
    private static final SoundMix LEAP = SoundMix.of(SoundEvents.ENTITY_GOAT_LONG_JUMP, 1.0F, 0.8F).and(SoundEvents.ENTITY_PHANTOM_FLAP, 0.8F, 0.9F);

    /** Who it is walking around at the moment. */
    private @Nullable PlayerEntity suitor;
    private Vec3d suitorStood = Vec3d.ZERO;
    private int courted;

    private float leap;
    private int wingbeatsLeft = WINGBEATS;
    private int wingbeatRest;
    private int airTicks;

    private int bowedAt = -BOW_TICKS;
    private int beatAt = -WINGBEAT_REST;
    private float spread;
    private float previousSpread;

    public GalehornEntity(EntityType<? extends GalehornEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createGalehornAttributes() {
        return createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 36.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.1).add(EntityAttributes.GENERIC_ARMOR, 4.0).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new CourtshipGoal());
        goalSelector.add(2, new EscapeDangerGoal(this, 1.5));
        goalSelector.add(3, new AnimalMateGoal(this, 1.0));
        goalSelector.add(4, new TemptGoal(this, 1.0, this::isHeather, false));
        goalSelector.add(5, new FollowParentGoal(this, 1.1));
        goalSelector.add(6, new FollowOwnerGoal(this, 1.2, 16.0F, 5.0F));
        goalSelector.add(7, new WanderAroundFarGoal(this, 0.7));
        goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        goalSelector.add(9, new LookAroundGoal(this));
    }

    private boolean isHeather(ItemStack stack) {
        return stack.isOf(ModBlocks.HEATHER.asItem()) || stack.isOf(ModItems.HEATHER_STRAW);
    }

    /** Only those who trust somebody have young ones in front of them. */
    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && isHeather(stack);
    }

    @Override
    public @Nullable PassiveEntity createChild(ServerWorld world, PassiveEntity mate) {
        GalehornEntity kid = ModEntities.GALEHORN.create(world);
        if (kid != null && getOwnerUuid() != null) {
            kid.setOwnerUuid(getOwnerUuid());
            kid.setTamed(true, true);
        }
        return kid;
    }

    // Making friends.

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!isTamed()) {
            if (!isHeather(stack) || isBaby() || suitor != null) {
                return super.interactMob(player, hand);
            }
            if (!getWorld().isClient) {
                stack.decrementUnlessCreative(1, player);
                beginCourtship(player);
            }
            return ActionResult.success(getWorld().isClient);
        }
        if (isHeather(stack) && getHealth() < getMaxHealth()) {
            if (!getWorld().isClient) {
                stack.decrementUnlessCreative(1, player);
                heal(HEATHER_HEALS);
                playSound(SoundEvents.ENTITY_GOAT_EAT, 1.0F, 0.8F);
            }
            return ActionResult.success(getWorld().isClient);
        }
        ActionResult fed = super.interactMob(player, hand);
        if (fed.isAccepted() || isBaby() || hasPassengers() || player.shouldCancelInteraction()) {
            return fed;
        }
        if (!getWorld().isClient) {
            player.setYaw(getYaw());
            player.setPitch(getPitch());
            player.startRiding(this);
        }
        return ActionResult.success(getWorld().isClient);
    }

    public void beginCourtship(PlayerEntity player) {
        suitor = player;
        suitorStood = player.getPos();
        courted = 0;
        GREET.playOn(this);
        player.sendMessage(Text.translatable("message.wizardingcraft.galehorn.still"), true);
    }

    public boolean isCourting() {
        return suitor != null;
    }

    private void endCourtship(PlayerEntity player, boolean trusts) {
        suitor = null;
        navigation.stop();
        ServerWorld world = (ServerWorld) getWorld();
        if (!trusts) {
            SHY.playOn(this);
            player.sendMessage(Text.translatable("message.wizardingcraft.galehorn.shy"), true);
            Vec3d away = getPos().subtract(player.getPos()).multiply(1.0, 0.0, 1.0);
            away = away.lengthSquared() < 1.0E-4 ? Vec3d.fromPolar(0.0F, getYaw()) : away.normalize();
            setVelocity(away.x * 0.6, 0.35, away.z * 0.6);
            return;
        }
        setOwner(player);
        setPersistent();
        world.sendEntityStatus(this, BOWS);
        TRUST.playOn(this);
        player.sendMessage(Text.translatable("message.wizardingcraft.galehorn.trust"), true);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.HEARTS, VfxPoint.on(this, getHeight() + 0.4)).colors(0xFF7FB2, LILAC).intensity(1.4F).ticks(40).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHOCKWAVE, player.getPos().add(0.0, 0.1, 0.0)).colors(LILAC, GOLD).intensity(5.0F).ticks(18).build());
    }

    // Riding.

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return isTamed() && getFirstPassenger() instanceof PlayerEntity rider ? rider : super.getControllingPassenger();
    }

    @Override
    protected void tickControlled(PlayerEntity rider, Vec3d input) {
        super.tickControlled(rider, input);
        setRotation(rider.getYaw(), rider.getPitch() * 0.5F);
        prevYaw = bodyYaw = headYaw = getYaw();
        if (isLogicalSideForUpdatingMovement() && isOnGround()) {
            wingbeatsLeft = WINGBEATS;
            if (leap > 0.0F) {
                double turn = getYaw() * MathHelper.RADIANS_PER_DEGREE;
                double ahead = input.z > 0.0 ? 0.45 * leap : 0.0;
                setVelocity(getVelocity().x - Math.sin(turn) * ahead, LOWEST_LEAP + LEAP_RANGE * leap, getVelocity().z + Math.cos(turn) * ahead);
                velocityDirty = true;
            }
            leap = 0.0F;
        }
    }

    @Override
    protected Vec3d getControlledMovementInput(PlayerEntity rider, Vec3d input) {
        float ahead = rider.forwardSpeed;
        return new Vec3d(rider.sidewaysSpeed * 0.5F, 0.0, ahead <= 0.0F ? ahead * 0.3F : ahead);
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity rider) {
        return (float) (getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED) * RUN_FACTOR);
    }

    /** Called by the rider's game when the jump key is let go. In the air it is a beat of the wings. */
    @Override
    public void setJumpStrength(int strength) {
        if (isOnGround()) {
            leap = Math.max(0.1F, MathHelper.clamp(strength / 90.0F, 0.0F, 1.0F));
        } else if (wingbeatsLeft > 0 && wingbeatRest == 0) {
            wingbeatsLeft--;
            wingbeatRest = WINGBEAT_REST;
            setVelocity(getVelocity().x, Math.max(getVelocity().y, 0.0) + WINGBEAT, getVelocity().z);
            airTicks = Math.max(airTicks, GLIDES_AFTER);
        }
    }

    @Override
    public boolean canJump() {
        return isTamed();
    }

    /** The same on the server, which tells everybody else. */
    @Override
    public void startJumping(int height) {
        if (!isOnGround() && wingbeatRest > 0) {
            return;
        }
        wingbeatRest = WINGBEAT_REST;
        (isOnGround() ? LEAP : BEAT).playOn(this);
        getWorld().sendEntityStatus(this, BEATS_WINGS);
    }

    @Override
    public void stopJumping() {
        leap = 0.0F;
    }

    @Override
    public void travel(Vec3d input) {
        if (isLogicalSideForUpdatingMovement() && isGliding() && getControllingPassenger() instanceof PlayerEntity rider) {
            glide(rider);
            updateLimbs(false);
        } else {
            super.travel(input);
        }
    }

    public boolean isGliding() {
        return airTicks >= GLIDES_AFTER && !isTouchingWater() && !isOnGround();
    }

    /** Looking down trades height for speed, and looking up slows it down until it only floats. */
    private void glide(PlayerEntity rider) {
        Vec3d velocity = getVelocity();
        float pitch = MathHelper.clamp(rider.getPitch(), -45.0F, 60.0F);
        double dive = Math.max(0.0, pitch / 60.0);
        double climb = Math.max(0.0, -pitch / 45.0);
        double speed = velocity.horizontalLength();
        double wanted = MathHelper.lerp(dive, CRUISE, DIVE) * (rider.forwardSpeed < 0.0F ? 0.4 : 1.0);
        wanted = MathHelper.lerp(climb, wanted, SLOWEST);
        // It gains speed quickly in a dive and carries it for a long time afterwards.
        speed += (wanted - speed) * (wanted > speed ? 0.05 : 0.018);
        double turn = getYaw() * MathHelper.RADIANS_PER_DEGREE;
        Vec3d heading = new Vec3d(-Math.sin(turn), 0.0, Math.cos(turn));
        Vec3d flat = velocity.multiply(1.0, 0.0, 1.0);
        flat = flat.lerp(heading.multiply(speed), 0.16);
        double lift = climb * Math.max(0.0, speed - SLOWEST) * 0.42;
        double falls = -SINK - dive * 0.62 * speed + lift;
        double y = velocity.y > falls ? Math.max(falls, velocity.y - 0.055) : velocity.y + (falls - velocity.y) * 0.2;
        setVelocity(flat.x, y, flat.z);
        move(MovementType.SELF, getVelocity());
        if (horizontalCollision) {
            setVelocity(getVelocity().multiply(0.6, 1.0, 0.6));
        }
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    protected void fall(double heightDifference, boolean onGround, BlockState state, BlockPos landedPosition) {
        fallDistance = 0.0F;
        for (Entity passenger : getPassengerList()) {
            passenger.fallDistance = 0.0F;
        }
    }

    @Override
    public void tick() {
        super.tick();
        airTicks = isOnGround() || isTouchingWater() ? 0 : airTicks + 1;
        wingbeatRest = Math.max(0, wingbeatRest - 1);
        previousSpread = spread;
        spread += ((isGliding() ? 1.0F : 0.0F) - spread) * (isGliding() ? 0.3F : 0.2F);
        if (!getWorld().isClient && suitor != null && (!suitor.isAlive() || suitor.getWorld() != getWorld())) {
            suitor = null;
        }
        // Without a rider it lets itself down gently.
        if (!getWorld().isClient && getControllingPassenger() == null && isGliding() && getVelocity().y < -SINK * 2.0) {
            setVelocity(getVelocity().multiply(1.0, 0.0, 1.0).add(0.0, -SINK * 2.0, 0.0));
        }
    }

    // How it moves on the client.

    @Override
    public void handleStatus(byte status) {
        if (status == BOWS) {
            bowedAt = age;
        } else if (status == BEATS_WINGS) {
            beatAt = age;
        } else {
            super.handleStatus(status);
        }
    }

    /** From 0, with folded wings, to 1. */
    public float spread(float tickDelta) {
        return MathHelper.lerp(tickDelta, previousSpread, spread);
    }

    /** Where it is in a beat of its wings, from 0 to 1, or 1 if it is not beating them. */
    public float wingbeat(float tickDelta) {
        return MathHelper.clamp((age + tickDelta - beatAt) / (WINGBEAT_REST + 2), 0.0F, 1.0F);
    }

    /** How deep it bows, from 0 to 1. */
    public float bow(float tickDelta) {
        float ticks = age + tickDelta - bowedAt;
        return ticks < 0.0F || ticks > BOW_TICKS ? 0.0F : MathHelper.clamp(Math.min(ticks / 8.0F, (BOW_TICKS - ticks) / 8.0F), 0.0F, 1.0F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_GOAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_GOAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_GOAT_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(hasPassengers() ? SoundEvents.ENTITY_HORSE_GALLOP : SoundEvents.ENTITY_GOAT_STEP, 0.2F, 1.0F);
    }

    @Override
    public float getSoundPitch() {
        return (isBaby() ? 1.2F : 0.7F) + 0.1F * random.nextFloat();
    }

    @Override
    public int getMinAmbientSoundDelay() {
        return 260;
    }

    /** Walks once around whoever gave it heather, and looks them over. */
    private final class CourtshipGoal extends Goal {
        private double from;

        private CourtshipGoal() {
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            return suitor != null;
        }

        @Override
        public boolean canStop() {
            return false;
        }

        @Override
        public boolean shouldRunEveryTick() {
            return true;
        }

        @Override
        public void start() {
            if (suitor != null) {
                from = Math.atan2(getZ() - suitor.getZ(), getX() - suitor.getX());
            }
        }

        @Override
        public void tick() {
            PlayerEntity player = suitor;
            if (player == null) {
                return;
            }
            courted++;
            if (player.getPos().distanceTo(suitorStood) > FIDGET || !player.getPos().isInRange(getPos(), 12.0)) {
                endCourtship(player, false);
                return;
            }
            if (courted >= COURTSHIP_TICKS) {
                endCourtship(player, true);
                return;
            }
            getLookControl().lookAt(player, 40.0F, 40.0F);
            if (courted % 4 == 1) {
                double angle = from + MathHelper.TAU * (courted + 9.0) / COURTSHIP_TICKS;
                navigation.startMovingTo(player.getX() + COURTSHIP_CIRCLE * Math.cos(angle), player.getY(), player.getZ() + COURTSHIP_CIRCLE * Math.sin(angle), 1.55);
            }
            if (courted % 10 == 5 && player instanceof ServerPlayerEntity) {
                SpellVfx.broadcast((ServerWorld) getWorld(), SpellVfxPayload.builder(VfxType.SPARKS, getPos().add(0.0, 1.2, 0.0)).target(player.getPos().add(0.0, 1.0, 0.0))
                        .colors(LILAC, GOLD).intensity(4.0F).ticks(14).build());
            }
        }
    }
}
