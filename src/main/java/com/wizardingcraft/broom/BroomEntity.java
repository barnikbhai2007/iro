package com.wizardingcraft.broom;

import com.wizardingcraft.effect.RestraintEffect;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellTimers;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.packet.s2c.play.VehicleMoveS2CPacket;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A flying broom. Like a boat it is flown by its rider's own client, so that it answers at once. The server flies it
 * when a computer player sits on it, when somebody has called it, and when nobody rides it at all.
 */
public class BroomEntity extends Entity implements BroomPilotable {
    /** How high the stick floats above the bottom of the broom. The broom and its rider turn about this point. */
    public static final double SHAFT_HEIGHT = 0.75;
    /** Where a rider is attached. The game puts a player's feet 0.6 blocks below that. */
    public static final double SEAT_HEIGHT = 0.77;
    public static final float WIDTH = 0.9F;
    public static final float HEIGHT = 1.0F;
    /** With somebody on it, so that their head does not end up in the ceiling. */
    private static final float RIDDEN_HEIGHT = 1.9F;
    public static final float MOST_ROLL = 28.0F;

    private static final byte STATUS_KNOCKED = 100;
    /** How long a hard knock throws a broom off, in ticks. */
    private static final int WOBBLE_TICKS = 34;
    private static final double LEAST_CONTROL = 0.25;

    private static final int SAFE_FALL_TICKS = 60;
    /** Blocks of air below a rider that call for a gentle fall. */
    private static final double HIGH_UP = 2.5;
    private static final double CRASH_SPEED = 0.6;
    private static final int LOAN_TICKS = 40;

    private static final TrackedData<Byte> KIND = DataTracker.registerData(BroomEntity.class, TrackedDataHandlerRegistry.BYTE);
    private static final TrackedData<Boolean> BOOSTING = DataTracker.registerData(BroomEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> HELD = DataTracker.registerData(BroomEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private static final SoundMix MOUNT = SoundMix.of(SoundEvents.ENTITY_HORSE_SADDLE, 0.6F, 1.25F)
            .and(SoundEvents.ENTITY_PHANTOM_FLAP, 0.7F, 1.4F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.8F, 0.9F);
    private static final SoundMix DISMOUNT = SoundMix.of(SoundEvents.ENTITY_HORSE_SADDLE, 0.4F, 1.6F)
            .and(SoundEvents.ENTITY_PHANTOM_FLAP, 0.5F, 1.1F);
    private static final SoundMix TAKE = SoundMix.of(SoundEvents.ENTITY_ITEM_PICKUP, 0.6F, 0.8F)
            .and(SoundEvents.BLOCK_BAMBOO_WOOD_HIT, 0.8F, 0.9F);
    private static final SoundMix BREAK = SoundMix.of(SoundEvents.BLOCK_BAMBOO_WOOD_BREAK, 1.0F, 0.9F)
            .and(SoundEvents.BLOCK_GRASS_BREAK, 0.8F, 0.8F);
    private static final SoundMix KNOCK = SoundMix.of(SoundEvents.BLOCK_BAMBOO_WOOD_HIT, 1.0F, 0.6F)
            .and(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.8F, 0.8F);

    /** What the pilot wants this tick. On the server this is what their client said last. */
    private BroomInput controls = BroomInput.NONE;
    private int wobble;
    private @Nullable BroomErrand errand;
    /** How often this broom has come from out of sight. A copy with a lower number than the ledger's is an old one. */
    private int calls;
    private boolean loaned;
    private int emptyTicks;

    /** Where the server says it is, and how many ticks are left to get there. */
    private double serverX;
    private double serverY;
    private double serverZ;
    private float serverYaw;
    private float serverPitch;
    private int lerpTicks;
    private @Nullable Vec3d watched;

    private float roll;
    private float previousRoll;
    private float rush;
    private float previousRush;

    public BroomEntity(EntityType<? extends BroomEntity> type, World world) {
        super(type, world);
        intersectionChecked = true;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(KIND, (byte) BroomKind.SANDPIPER.ordinal());
        builder.add(BOOSTING, false);
        builder.add(HELD, false);
    }

    public BroomKind kind() {
        return BroomKind.byIndex(dataTracker.get(KIND));
    }

    public void setKind(BroomKind kind) {
        dataTracker.set(KIND, (byte) kind.ordinal());
    }

    /** Lends it out: it cannot be taken away, and leaves by itself once nobody rides it. */
    public void lend() {
        loaned = true;
    }

    public boolean isLoaned() {
        return loaned;
    }

    /** Keeps it hovering on the spot, whatever its pilot wants, until it is let go. */
    public void hold(boolean held) {
        dataTracker.set(HELD, held);
    }

    public boolean isHeld() {
        return dataTracker.get(HELD);
    }

    /** Puts it somewhere else, with whoever sits on it. A player's own client flies it, so that has to hear about it. */
    public void place(Vec3d pos, float yaw) {
        refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0.0F);
        setVelocity(Vec3d.ZERO);
        if (getControllingPassenger() instanceof ServerPlayerEntity pilot) {
            pilot.networkHandler.sendPacket(new VehicleMoveS2CPacket(this));
        }
    }

    int calls() {
        return calls;
    }

    void setCalls(int calls) {
        this.calls = calls;
    }

    // Riding.

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (hasPassengers() || player.hasVehicle()) {
            return ActionResult.PASS;
        }
        if (player.shouldCancelInteraction()) {
            if (loaned) {
                return ActionResult.PASS;
            }
            if (player instanceof ServerPlayerEntity taker) {
                takeAway(taker);
            }
            return ActionResult.success(getWorld().isClient);
        }
        if (player instanceof ServerPlayerEntity rider) {
            carry(rider);
        }
        return ActionResult.success(getWorld().isClient);
    }

    /** Takes a player on board, and from then on answers their call. */
    public void carry(ServerPlayerEntity rider) {
        errand = null;
        noClip = false;
        if (!rider.startRiding(this, true)) {
            return;
        }
        MOUNT.playOn(this);
        if (!loaned) {
            BroomCalling.bind(rider, this);
        }
    }

    private void takeAway(ServerPlayerEntity taker) {
        ItemStack stack = asStack();
        discard();
        TAKE.playOn(taker);
        if (taker.getMainHandStack().isEmpty()) {
            taker.setStackInHand(Hand.MAIN_HAND, stack);
        } else {
            taker.getInventory().offerOrDrop(stack);
        }
    }

    /**
     * Gives a broom out of a bag the identity it had before. If that one is out already, which takes a creative
     * player, this is a new one.
     */
    public void recognize(ServerWorld world, @Nullable UUID id) {
        BroomLedger ledger = BroomLedger.get(world.getServer());
        if (id != null && ledger.whereabouts(id).isEmpty() && world.getEntity(id) == null) {
            setUuid(id);
            calls = ledger.calls(id);
        }
    }

    /** The item this broom came from, which still is the same broom. */
    public ItemStack asStack() {
        return ModItems.BROOMS.get(kind()).stackOf(this);
    }

    @Override
    protected Text getDefaultName() {
        return ModItems.BROOMS.get(kind()).getName();
    }

    @Override
    public ItemStack getPickBlockStack() {
        return new ItemStack(ModItems.BROOMS.get(kind()));
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return !hasPassengers();
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        controls = BroomInput.NONE;
        calculateDimensions();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        controls = BroomInput.NONE;
        dataTracker.set(BOOSTING, false);
        dataTracker.set(HELD, false);
        calculateDimensions();
        if (getWorld() instanceof ServerWorld world && passenger instanceof LivingEntity rider && rider.isAlive() && !rider.isRemoved()) {
            letGo(world, rider);
        }
    }

    /** Whoever jumps off in mid-air keeps their speed, and falls gently for a while. */
    private void letGo(ServerWorld world, LivingEntity rider) {
        DISMOUNT.playOn(this);
        Box below = rider.getBoundingBox().stretch(0.0, -HIGH_UP, 0.0);
        if (!world.isSpaceEmpty(rider, below)) {
            return;
        }
        rider.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, SAFE_FALL_TICKS, 0, false, false, true));
        Vec3d momentum = getVelocity();
        // The game tells the client of a new place to stand first, and that stops it dead.
        SpellTimers.after(world, 1, () -> {
            if (rider.isAlive() && !rider.hasVehicle()) {
                rider.setVelocity(momentum);
                rider.velocityModified = true;
            }
        });
    }

    /** Beside the broom if there is something to stand on, and otherwise right where the rider sat. */
    @Override
    public Vec3d updatePassengerForDismount(LivingEntity passenger) {
        Vec3d seat = getPos().add(0.0, SEAT_HEIGHT - 0.6, 0.0);
        Vec3d aside = seat.add(Vec3d.fromPolar(0.0F, getYaw() - 90.0F).multiply(0.8));
        Box beside = passenger.getDimensions(passenger.getPose()).getBoxAt(aside);
        World world = getWorld();
        boolean hasFooting = !world.isSpaceEmpty(passenger, beside.offset(0.0, -0.9, 0.0));
        return hasFooting && world.isSpaceEmpty(passenger, beside) ? aside : seat;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity rider ? rider : null;
    }

    @Override
    protected Vec3d getPassengerAttachmentPos(Entity passenger, EntityDimensions dimensions, float scaleFactor) {
        return new Vec3d(0.0, SEAT_HEIGHT, 0.0);
    }

    @Override
    protected void updatePassengerPosition(Entity passenger, PositionUpdater positionUpdater) {
        super.updatePassengerPosition(passenger, positionUpdater);
        passenger.setBodyYaw(getYaw());
    }

    @Override
    public EntityDimensions getDimensions(EntityPose pose) {
        EntityDimensions dimensions = super.getDimensions(pose);
        return hasPassengers() ? EntityDimensions.changing(dimensions.width(), RIDDEN_HEIGHT) : dimensions;
    }

    /** With somebody on it a broom is out of reach, so that spells and arrows find the rider instead. */
    @Override
    public boolean canHit() {
        return !isRemoved() && !hasPassengers();
    }

    @Override
    public float getStepHeight() {
        return 1.0F;
    }

    @Override
    protected MoveEffect getMoveEffect() {
        return MoveEffect.NONE;
    }

    // Flying.

    /** What the pilot at this end wants: a computer player on the server, or the player whose client this is. */
    public void steer(BroomInput input) {
        controls = input;
        if (!getWorld().isClient) {
            dataTracker.set(BOOSTING, input.boost() && input.throttle() > 0.0F);
        }
    }

    @Override
    public void acceptPilotInput(ServerPlayerEntity pilot, BroomInput input) {
        if (pilot == getControllingPassenger()) {
            steer(input);
        }
    }

    public BroomInput controls() {
        return controls;
    }

    public boolean isBoosting() {
        return isFlownHere() && hasPassengers() ? controls.boost() && controls.throttle() > 0.0F : dataTracker.get(BOOSTING);
    }

    /** How fast it is, from 0 at a standstill to 1 at the top speed it has without a boost. */
    public double speedShare() {
        return getVelocity().length() / kind().topStep();
    }

    private boolean isFlownHere() {
        return isLogicalSideForUpdatingMovement();
    }

    @Override
    public void tick() {
        if (getWorld() instanceof ServerWorld world && isLeftover(world)) {
            discard();
            return;
        }
        super.tick();
        wobble = Math.max(0, wobble - 1);
        if (isFlownHere()) {
            lerpTicks = 0;
            updateTrackedPosition(getX(), getY(), getZ());
            fly();
        } else {
            followServer();
        }
        checkBlockCollision();
        if (getWorld().isClient) {
            swing();
        }
    }

    /** An old copy of a broom that has been called away since, or a loan that nobody uses any more. */
    private boolean isLeftover(ServerWorld world) {
        emptyTicks = hasPassengers() || errand != null ? 0 : emptyTicks + 1;
        return loaned ? emptyTicks > LOAN_TICKS : BroomLedger.get(world.getServer()).isOutdated(getUuid(), calls);
    }

    private void fly() {
        LivingEntity pilot = getControllingPassenger();
        if (pilot != null) {
            BroomInput input = controls;
            if (RestraintEffect.holds(pilot)) {
                input = new BroomInput(getPitch(), getYaw(), 0.0F, false, false);
            } else if (isHeld()) {
                input = new BroomInput(0.0F, controls.yaw(), -1.0F, false, false);
            }
            BroomFlight.Motion motion = BroomFlight.step(kind(), new BroomFlight.Motion(getVelocity(), getPitch(), getYaw()), input, control());
            setVelocity(motion.velocity());
            setPitch(motion.pitch());
            setYaw(motion.yaw());
        } else if (errand == null || !errand.steer()) {
            errand = null;
            noClip = false;
            settle();
        }
        if (isTouchingWater() && !noClip) {
            setVelocity(getVelocity().multiply(0.86).add(0.0, 0.035, 0.0));
        }
        double before = getVelocity().length();
        move(MovementType.SELF, getVelocity());
        if (pilot != null && before - getVelocity().length() > CRASH_SPEED) {
            wobble = WOBBLE_TICKS / 2;
            // Whoever flies into a wall hears it on their own client.
            PlayerEntity listener = pilot instanceof PlayerEntity player ? player : null;
            getWorld().playSoundFromEntity(listener, this, SoundEvents.BLOCK_BAMBOO_WOOD_HIT, getSoundCategory(), 1.0F, 0.8F);
        }
    }

    /** Without a rider it sinks until it floats a little above the ground. */
    private void settle() {
        Vec3d slower = getVelocity().multiply(0.9);
        setVelocity(slower.x, Math.max(slower.y - 0.012, -0.1), slower.z);
        setPitch(getPitch() * 0.85F);
    }

    private double control() {
        return MathHelper.lerp((double) wobble / WOBBLE_TICKS, 1.0, LEAST_CONTROL);
    }

    /** Shows where another side flies it, and works out how fast that is. */
    private void followServer() {
        if (lerpTicks > 0) {
            lerpPosAndRotation(lerpTicks, serverX, serverY, serverZ, serverYaw, serverPitch);
            lerpTicks--;
        }
        Vec3d here = getPos();
        Vec3d moved = watched == null ? Vec3d.ZERO : here.subtract(watched);
        watched = here;
        // A teleport is not a speed.
        setVelocity(moved.lengthSquared() > 36.0 ? Vec3d.ZERO : getVelocity().lerp(moved, 0.45));
    }

    @Override
    public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int interpolationSteps) {
        serverX = x;
        serverY = y;
        serverZ = z;
        serverYaw = yaw;
        serverPitch = pitch;
        lerpTicks = interpolationSteps;
    }

    @Override
    public double getLerpTargetX() {
        return lerpTicks > 0 ? serverX : getX();
    }

    @Override
    public double getLerpTargetY() {
        return lerpTicks > 0 ? serverY : getY();
    }

    @Override
    public double getLerpTargetZ() {
        return lerpTicks > 0 ? serverZ : getZ();
    }

    @Override
    public float getLerpTargetPitch() {
        return lerpTicks > 0 ? serverPitch : getPitch();
    }

    @Override
    public float getLerpTargetYaw() {
        return lerpTicks > 0 ? serverYaw : getYaw();
    }

    /** Sends it off to somebody who called it. */
    void setErrand(BroomErrand errand) {
        this.errand = errand;
        noClip = true;
    }

    public boolean isOnErrand() {
        return errand != null;
    }

    // Knocks.

    /** Throws the broom off its course and leaves it hard to fly for a moment. For the server. */
    public void knock(Vec3d push) {
        setVelocity(getVelocity().add(push));
        velocityModified = true;
        wobble = WOBBLE_TICKS;
        getWorld().sendEntityStatus(this, STATUS_KNOCKED);
        KNOCK.playOn(this);
    }

    /** How much a knock still shakes it, from 1 down to 0. */
    public float wobble(float tickDelta) {
        return wobble == 0 ? 0.0F : MathHelper.clamp((wobble - tickDelta) / WOBBLE_TICKS, 0.0F, 1.0F);
    }

    @Override
    public void handleStatus(byte status) {
        if (status == STATUS_KNOCKED) {
            wobble = WOBBLE_TICKS;
        } else {
            super.handleStatus(status);
        }
    }

    /** One blow takes it down, unless somebody is riding it. */
    @Override
    public boolean damage(DamageSource source, float amount) {
        if (isRemoved() || isInvulnerableTo(source) || hasPassengers() || loaned) {
            return false;
        }
        boolean byPlayer = source.getAttacker() instanceof PlayerEntity;
        if (!byPlayer && !source.isIn(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        if (!getWorld().isClient) {
            boolean spares = byPlayer && ((PlayerEntity) source.getAttacker()).isCreative() && !hasCustomName();
            ItemStack stack = asStack();
            discard();
            BREAK.playOn(this);
            if (!spares) {
                dropStack(stack, 0.4F);
            }
        }
        return true;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (getWorld() instanceof ServerWorld world && reason.shouldDestroy() && !loaned && !isRemoved()) {
            BroomLedger.get(world.getServer()).gone(this);
        }
        super.remove(reason);
    }

    // How it looks.

    /** Leans it into its turns, and lays the rider down along the stick as it gets faster. */
    private void swing() {
        previousRoll = roll;
        previousRush = rush;
        double speed = speedShare();
        float turned = MathHelper.wrapDegrees(getYaw() - prevYaw);
        float wanted = hasPassengers() ? MathHelper.clamp(turned * 4.4F, -MOST_ROLL, MOST_ROLL) * (float) Math.min(1.0, 0.35 + speed) : 0.0F;
        roll += (wanted - roll) * 0.17F;
        rush += ((float) Math.min(1.3, speed) - rush) * 0.14F;
    }

    /** Degrees it leans to its right, with whatever a knock adds. */
    public float roll(float tickDelta) {
        float shaken = wobble(tickDelta);
        float shake = shaken * shaken * 24.0F * MathHelper.sin((age + tickDelta) * 1.15F);
        return MathHelper.lerp(tickDelta, previousRoll, roll) + shake;
    }

    /** From 0 when it hovers to 1 at its top speed, and a little more with a boost. Slower to change than the speed itself. */
    public float rush(float tickDelta) {
        return MathHelper.lerp(tickDelta, previousRush, rush);
    }

    public float pitch(float tickDelta) {
        return MathHelper.lerp(tickDelta, prevPitch, getPitch());
    }

    public float yaw(float tickDelta) {
        return MathHelper.lerpAngleDegrees(tickDelta, prevYaw, getYaw());
    }

    /** It is never quite still while it hovers. In blocks. */
    public double bob(float tickDelta) {
        double calm = 1.0 - Math.min(1.0, rush(tickDelta) * 2.5);
        return Math.sin((age + tickDelta) * 0.11 + getId()) * 0.055 * calm;
    }

    // Saving.

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        BroomKind.CODEC.parse(NbtOps.INSTANCE, nbt.get("Kind")).result().ifPresent(this::setKind);
        calls = nbt.getInt("Calls");
        loaned = nbt.getBoolean("Loaned");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putString("Kind", kind().asString());
        nbt.putInt("Calls", calls);
        nbt.putBoolean("Loaned", loaned);
    }
}
