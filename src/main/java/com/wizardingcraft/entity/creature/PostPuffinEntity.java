package com.wizardingcraft.entity.creature;

import com.wizardingcraft.advancement.Deed;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.post.PostAddress;
import com.wizardingcraft.post.PuffinPost;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.Flutterer;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.FlyGoal;
import net.minecraft.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SitGoal;
import net.minecraft.entity.ai.goal.SitOnOwnerShoulderGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.TameableShoulderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.ItemTags;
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

/** A round little bird with a satchel. It can be won over with fish, sits on shoulders and carries the post. */
public class PostPuffinEntity extends TameableShoulderEntity implements Flutterer {
    /** Where it is on its round. */
    private enum Errand { NONE, CLIMBS, COMES_DOWN }

    private static final TrackedData<ItemStack> PARCEL = DataTracker.registerData(PostPuffinEntity.class, TrackedDataHandlerRegistry.ITEM_STACK);

    private static final int TAME_CHANCE = 3;
    private static final float FISH_HEALS = 3.0F;
    private static final int CLIMB_TICKS = 44;
    private static final double CLIMB = 0.3;
    private static final double GLIDE = 0.42;
    private static final double ARRIVES = 1.7;
    /** If something is in the way for this long, it takes a short cut. */
    private static final int LOSES_PATIENCE = 160;

    private static final SoundMix CALL = SoundMix.of(SoundEvents.ENTITY_PARROT_AMBIENT, 1.0F, 0.6F).and(SoundEvents.ENTITY_CHICKEN_AMBIENT, 0.5F, 0.6F);
    private static final SoundMix TAKE_OFF = SoundMix.of(SoundEvents.ENTITY_PARROT_FLY, 1.4F, 0.8F).and(SoundEvents.ENTITY_PHANTOM_FLAP, 0.5F, 1.6F);
    private static final SoundMix DELIVERS = SoundMix.of(SoundEvents.BLOCK_BELL_USE, 0.6F, 1.8F).and(SoundEvents.ITEM_BUNDLE_DROP_CONTENTS, 1.2F, 1.0F)
            .and(SoundEvents.ENTITY_PARROT_AMBIENT, 1.0F, 0.8F);

    private Errand errand = Errand.NONE;
    private int errandTicks;
    private @Nullable PostAddress sender;
    private @Nullable PostAddress to;
    private Vec3d landing = Vec3d.ZERO;

    public PostPuffinEntity(EntityType<? extends PostPuffinEntity> type, World world) {
        super(type, world);
        moveControl = new FlightMoveControl(this, 10, false);
    }

    public static DefaultAttributeContainer.Builder createPuffinAttributes() {
        return createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 10.0).add(EntityAttributes.GENERIC_FLYING_SPEED, 0.5)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.22);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new ErrandGoal());
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(1, new EscapeDangerGoal(this, 1.3));
        goalSelector.add(2, new SitGoal(this));
        goalSelector.add(3, new TemptGoal(this, 1.1, this::isFish, false));
        goalSelector.add(4, new FollowOwnerGoal(this, 1.1, 6.0F, 1.5F));
        goalSelector.add(5, new SitOnOwnerShoulderGoal(this));
        goalSelector.add(6, new FlyGoal(this, 0.9));
        goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        goalSelector.add(8, new LookAroundGoal(this));
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        BirdNavigation navigation = new BirdNavigation(this, world);
        navigation.setCanPathThroughDoors(false);
        navigation.setCanSwim(true);
        navigation.setCanEnterOpenDoors(true);
        return navigation;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(PARCEL, ItemStack.EMPTY);
    }

    private boolean isFish(ItemStack stack) {
        return stack.isIn(ItemTags.FISHES);
    }

    /** What it has in its bill. */
    public ItemStack parcel() {
        return dataTracker.get(PARCEL);
    }

    /** Whether it is out with the post. */
    public boolean isBusy() {
        return errand != Errand.NONE;
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (isBusy()) {
            return ActionResult.PASS;
        }
        if (!isTamed()) {
            if (!isFish(stack)) {
                return super.interactMob(player, hand);
            }
            if (!getWorld().isClient) {
                stack.decrementUnlessCreative(1, player);
                playSound(SoundEvents.ENTITY_PARROT_EAT, 1.0F, 0.8F);
                if (random.nextInt(TAME_CHANCE) == 0 || player.isCreative()) {
                    setOwner(player);
                    setPersistent();
                    getWorld().sendEntityStatus(this, EntityStatuses.ADD_POSITIVE_PLAYER_REACTION_PARTICLES);
                    player.sendMessage(Text.translatable("message.wizardingcraft.post.tamed"), true);
                } else {
                    getWorld().sendEntityStatus(this, EntityStatuses.ADD_NEGATIVE_PLAYER_REACTION_PARTICLES);
                }
            }
            return ActionResult.success(getWorld().isClient);
        }
        if (!isOwner(player)) {
            return super.interactMob(player, hand);
        }
        if (isFish(stack) && getHealth() < getMaxHealth()) {
            if (!getWorld().isClient) {
                stack.decrementUnlessCreative(1, player);
                heal(FISH_HEALS);
                playSound(SoundEvents.ENTITY_PARROT_EAT, 1.0F, 0.8F);
            }
            return ActionResult.success(getWorld().isClient);
        }
        if (player instanceof ServerPlayerEntity owner) {
            if (hand == Hand.MAIN_HAND && !stack.isEmpty()) {
                CALL.playOn(this);
                PuffinPost.ask(owner, this);
            } else {
                setSitting(!isSitting());
                navigation.stop();
            }
        }
        return ActionResult.success(getWorld().isClient);
    }

    // Post.

    /** With something in its bill it flies up and out of sight. */
    public void takeOff(ItemStack parcel, PostAddress from, PostAddress destination) {
        dataTracker.set(PARCEL, parcel);
        sender = from;
        to = destination;
        begin(Errand.CLIMBS);
        TAKE_OFF.playOn(this);
    }

    /** It comes into sight near the place where it is wanted. */
    public void comeDown(ItemStack parcel, PostAddress from, PostAddress destination, Vec3d at) {
        dataTracker.set(PARCEL, parcel);
        sender = from;
        to = destination;
        landing = at;
        begin(Errand.COMES_DOWN);
    }

    private void begin(Errand next) {
        errand = next;
        errandTicks = 0;
        setSitting(false);
        setInSittingPose(false);
        setPersistent();
    }

    private void climb() {
        double turn = getYaw() * MathHelper.RADIANS_PER_DEGREE;
        setYaw(getYaw() + 5.0F);
        setBodyYaw(getYaw());
        setHeadYaw(getYaw());
        double ease = Math.min(1.0, errandTicks / 8.0);
        setVelocity(-Math.sin(turn) * 0.24 * ease, CLIMB * ease, Math.cos(turn) * 0.24 * ease);
        if (errandTicks > CLIMB_TICKS && sender != null && to != null) {
            SpellVfx.broadcast((ServerWorld) getWorld(), SpellVfxPayload.builder(VfxType.BURST, getPos().add(0.0, 0.4, 0.0)).colors(0xFFFFFF, 0xFFDB66).intensity(0.35F).ticks(12).build());
            ItemStack parcel = parcel();
            dataTracker.set(PARCEL, ItemStack.EMPTY);
            PostAddress from = sender;
            PostAddress destination = to;
            finish();
            PuffinPost.vanish(this, parcel, from, destination);
        }
    }

    private void finish() {
        errand = Errand.NONE;
        errandTicks = 0;
        sender = null;
        to = null;
    }

    private void approach() {
        ServerPlayerEntity recipient = to != null && to.person() && getServer() != null ? getServer().getPlayerManager().getPlayer(to.id()) : null;
        if (recipient != null && recipient.getWorld() == getWorld()) {
            landing = recipient.getPos();
        }
        Vec3d at = recipient == null ? landing.add(0.0, 0.3, 0.0) : landing.add(0.0, 0.9, 0.0);
        if (errandTicks > LOSES_PATIENCE) {
            requestTeleport(at.x, at.y, at.z);
        }
        Vec3d way = at.subtract(getPos());
        double distance = way.length();
        if (distance < ARRIVES) {
            arrive(recipient);
            return;
        }
        Vec3d wanted = way.multiply(Math.min(GLIDE, 0.08 + distance * 0.12) / distance);
        setVelocity(getVelocity().lerp(wanted, 0.25));
        if (horizontalCollision) {
            setVelocity(getVelocity().add(0.0, 0.18, 0.0));
        }
        setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), 18.0F));
        setBodyYaw(getYaw());
        setHeadYaw(getYaw());
    }

    private void arrive(@Nullable ServerPlayerEntity recipient) {
        ServerWorld world = (ServerWorld) getWorld();
        ItemStack parcel = parcel();
        PostAddress from = sender;
        PostAddress here = to;
        if (from == null || here == null) {
            finish();
            return;
        }
        boolean home = here.equals(from);
        if (!parcel.isEmpty()) {
            dataTracker.set(PARCEL, ItemStack.EMPTY);
            DELIVERS.playOn(this);
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.CONFETTI, VfxPoint.on(this, 0.5)).colors(0xFFF8E0, 0xFF9434).intensity(0.5F).ticks(20).build());
            if (recipient != null) {
                recipient.sendMessage(home ? Text.translatable("message.wizardingcraft.post.returned", parcel.getName())
                        : Text.translatable("message.wizardingcraft.post.received", parcel.getName(), from.displayName()), false);
                recipient.getInventory().offerOrDrop(parcel);
            } else {
                PuffinPost.putDown(world, getPos(), parcel);
            }
        }
        if (home) {
            finish();
            CALL.playOn(this);
        } else {
            if (from.person()) {
                Deed.PUFFIN_DELIVERED.by(world.getServer().getPlayerManager().getPlayer(from.id()));
            }
            takeOff(ItemStack.EMPTY, from, from);
        }
    }

    /** Off duty it lets itself down slowly, like all birds. */
    @Override
    public void tickMovement() {
        super.tickMovement();
        if (!isOnGround() && getVelocity().y < 0.0 && !isBusy()) {
            setVelocity(getVelocity().multiply(1.0, 0.6, 1.0));
        }
    }

    @Override
    public boolean isInAir() {
        return !isOnGround();
    }

    @Override
    public boolean isPushable() {
        return !isBusy();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        // Nobody shoots the postman.
        return super.isInvulnerableTo(source) || isBusy() && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return false;
    }

    @Override
    public @Nullable PassiveEntity createChild(ServerWorld world, PassiveEntity mate) {
        return null;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (isBusy() && sender != null && to != null) {
            RegistryOps<NbtElement> ops = RegistryOps.of(NbtOps.INSTANCE, getRegistryManager());
            nbt.putString("Errand", errand.name());
            nbt.put("Parcel", ItemStack.OPTIONAL_CODEC.encodeStart(ops, parcel()).getOrThrow());
            nbt.put("Sender", PostAddress.CODEC.encodeStart(ops, sender).getOrThrow());
            nbt.put("Destination", PostAddress.CODEC.encodeStart(ops, to).getOrThrow());
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("Errand")) {
            RegistryOps<NbtElement> ops = RegistryOps.of(NbtOps.INSTANCE, getRegistryManager());
            dataTracker.set(PARCEL, ItemStack.OPTIONAL_CODEC.parse(ops, nbt.get("Parcel")).result().orElse(ItemStack.EMPTY));
            sender = PostAddress.CODEC.parse(ops, nbt.get("Sender")).result().orElse(null);
            to = PostAddress.CODEC.parse(ops, nbt.get("Destination")).result().orElse(null);
            // Wherever it was going, it is quickest to fly up again and start over.
            errand = sender == null || to == null ? Errand.NONE : Errand.CLIMBS;
            errandTicks = 0;
        }
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    protected void fall(double heightDifference, boolean onGround, BlockState state, BlockPos landedPosition) {
        fallDistance = 0.0F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_PARROT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PARROT_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.ENTITY_CHICKEN_STEP, 0.12F, 1.3F);
    }

    @Override
    public float getSoundPitch() {
        return 0.6F + 0.12F * random.nextFloat();
    }

    /** While it carries the post it thinks of nothing else. */
    private final class ErrandGoal extends Goal {
        private ErrandGoal() {
            setControls(EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
        }

        @Override
        public boolean canStart() {
            return isBusy();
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
            navigation.stop();
            setNoGravity(true);
        }

        @Override
        public void stop() {
            setNoGravity(false);
        }

        @Override
        public void tick() {
            errandTicks++;
            if (errand == Errand.CLIMBS) {
                climb();
            } else if (errand == Errand.COMES_DOWN) {
                approach();
            }
        }
    }
}
