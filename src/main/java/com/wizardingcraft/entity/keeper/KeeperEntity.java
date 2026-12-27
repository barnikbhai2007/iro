package com.wizardingcraft.entity.keeper;

import com.wizardingcraft.network.payload.FloatingTextPayload;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAtCustomerGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.village.TradeOffer;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Somebody with a shop: stays behind the counter, greets whoever comes in, and trades for Glims. */
public class KeeperEntity extends MerchantEntity {
    private static final String HOME_YAW = "HomeYaw";
    private static final int GREETINGS = 3;
    private static final double GREETS_WITHIN = 5.0;
    /** Nobody is greeted again before five minutes are over. */
    private static final int GREETS_AGAIN_AFTER = 6_000;
    private static final int GREETING_TICKS = 80;
    private static final int GREETING_COLOR = 0xFFE9B8;
    private static final float WATCHES = 8.0F;
    /** Tells the clients that somebody is being greeted. */
    private static final byte GREETS = 100;
    private static final int GESTURE_TICKS = 44;

    private final KeeperRole role;
    private final Map<UUID, Long> greeted = new HashMap<>();
    /** Where they look when nobody is there. */
    private float homeYaw = Float.NaN;
    private int gestureFrom = -GESTURE_TICKS;

    public KeeperEntity(EntityType<? extends KeeperEntity> type, World world, KeeperRole role) {
        super(type, world);
        this.role = role;
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.0);
    }

    public KeeperRole role() {
        return role;
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new LookAtCustomerGoal(this));
        goalSelector.add(2, new LookAtEntityGoal(this, PlayerEntity.class, WATCHES, 1.0F));
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (Float.isNaN(homeYaw)) {
            homeYaw = getYaw();
        }
        if (age % 10 != 0 || !(getWorld() instanceof ServerWorld world)) {
            return;
        }
        PlayerEntity nearest = world.getClosestPlayer(this, WATCHES);
        if (nearest == null) {
            Vec3d ahead = getEyePos().add(Vec3d.fromPolar(4.0F, homeYaw).multiply(4.0));
            getLookControl().lookAt(ahead.x, ahead.y, ahead.z, 12.0F, 40.0F);
        } else if (nearest instanceof ServerPlayerEntity guest && !hasCustomer() && isInRange(guest, GREETS_WITHIN) && canSee(guest)) {
            greet(world, guest);
        }
    }

    private void greet(ServerWorld world, ServerPlayerEntity guest) {
        long now = world.getTime();
        Long last = greeted.get(guest.getUuid());
        if (last != null && now - last < GREETS_AGAIN_AFTER) {
            return;
        }
        greeted.put(guest.getUuid(), now);
        world.sendEntityStatus(this, GREETS);
        Text words = Text.translatable(getType().getTranslationKey() + ".greeting." + random.nextInt(GREETINGS), guest.getDisplayName());
        SpellVfx.broadcast(world, new FloatingTextPayload(getEyePos().add(0.0, 0.75, 0.0), words, Text.empty(), GREETING_COLOR, 0.65F, GREETING_TICKS));
        SoundMix.of(SoundEvents.ENTITY_VILLAGER_AMBIENT, 0.8F, role.voice()).playOn(this);
    }

    @Override
    public void handleStatus(byte status) {
        if (status == GREETS) {
            gestureFrom = age;
        } else {
            super.handleStatus(status);
        }
    }

    /** How far an arm is raised to greet somebody, from 0 to 1. Only clients know. */
    public float greeting(float tickDelta) {
        float share = MathHelper.clamp((age - gestureFrom + tickDelta) / GESTURE_TICKS, 0.0F, 1.0F);
        float raised = Math.min(1.0F, 2.4F * MathHelper.sin(MathHelper.PI * share));
        return raised * raised * (3.0F - 2.0F * raised);
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || !isAlive() || hasCustomer()) {
            return super.interactMob(player, hand);
        }
        player.incrementStat(Stats.TALKED_TO_VILLAGER);
        if (!getWorld().isClient) {
            setCustomer(player);
            sendOffers(player, getDisplayName(), 1);
            SoundMix.of(SoundEvents.ENTITY_VILLAGER_TRADE, 0.8F, role.voice()).playOn(this);
        }
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    protected void fillRecipes() {
        offers = role.offers();
    }

    @Override
    protected void afterUsing(TradeOffer offer) {
        SoundMix.of(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 1.5F).and(SoundEvents.ITEM_ARMOR_EQUIP_CHAIN.value(), 0.6F, 1.8F).playOn(this);
    }

    @Override
    public boolean isLeveledMerchant() {
        return false;
    }

    @Override
    public SoundEvent getYesSound() {
        return SoundEvents.ENTITY_VILLAGER_YES;
    }

    @Override
    public float getSoundPitch() {
        return role.voice();
    }

    /** The counter of a shop is a safe place. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushAway(Entity entity) {
        // Whoever leans over the counter is not shoved out of the shop.
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public @Nullable PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        return null;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        // Always made anew, so that old worlds get new wares.
        nbt.remove("Offers");
        if (!Float.isNaN(homeYaw)) {
            nbt.putFloat(HOME_YAW, homeYaw);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains(HOME_YAW, NbtElement.FLOAT_TYPE)) {
            homeYaw = nbt.getFloat(HOME_YAW);
        }
    }
}
