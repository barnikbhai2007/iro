package com.wizardingcraft.entity.galeball;

import com.wizardingcraft.galeball.Carrying;
import com.wizardingcraft.galeball.CinderFlight;
import com.wizardingcraft.galeball.GaleballMatch;
import com.wizardingcraft.galeball.Matches;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SoundMix;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.UUID;

/** The Cinder: a live coal in a wicker cage, while nobody has it. Whoever it touches catches it. */
public class CinderEntity extends BallEntity {
    public static final float SIZE = 0.6F;

    /** From the ball to the body of whoever catches it, in blocks: on a broom, and on foot. */
    private static final double REACH_FLYING = 1.3;
    private static final double REACH_ON_FOOT = 0.6;
    /** How long it takes until the one who threw it can catch it again. */
    private static final int THROWER_REST = 14;
    private static final double BOUNCE = 0.55;
    private static final double ROLL = 0.93;
    private static final double LYING_STILL = 0.09;
    private static final double KICK = 0.9;

    private static final SoundMix CATCH = SoundMix.of(SoundEvents.ENTITY_ITEM_PICKUP, 0.7F, 0.7F)
            .and(SoundEvents.BLOCK_BAMBOO_WOOD_HIT, 1.0F, 1.1F)
            .and(SoundEvents.ENTITY_BLAZE_SHOOT, 0.25F, 1.7F);
    private static final SoundMix THROW = SoundMix.of(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.8F, 0.8F)
            .and(SoundEvents.ENTITY_BLAZE_SHOOT, 0.4F, 1.3F)
            .and(SoundEvents.ENTITY_SNOWBALL_THROW, 1.0F, 0.6F);
    private static final SoundMix THUD = SoundMix.of(SoundEvents.BLOCK_BAMBOO_WOOD_HIT, 1.0F, 0.8F)
            .and(SoundEvents.BLOCK_BASALT_HIT, 0.8F, 1.2F);

    private @Nullable UUID thrower;
    private int throwerRest;
    private int untouchable;

    public CinderEntity(EntityType<? extends CinderEntity> type, World world) {
        super(type, world);
    }

    /** Lets a ball fly. It still belongs to the match that its item came from. */
    public static CinderEntity release(ServerWorld world, Vec3d middle, Vec3d velocity, ItemStack from, @Nullable Entity thrower) {
        CinderEntity ball = new CinderEntity(ModEntities.CINDER, world);
        ball.setMatch(from.getOrDefault(ModComponents.MATCH, 0));
        ball.setPosition(middle.add(0.0, -SIZE / 2.0, 0.0));
        ball.setVelocity(velocity);
        if (thrower != null) {
            ball.thrower = thrower.getUuid();
            ball.throwerRest = THROWER_REST;
            THROW.playAt(world, middle);
        }
        world.spawnEntity(ball);
        return ball;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        // Where it is and how fast it goes is all there is to know about it.
    }

    /** For so many ticks nobody can catch it. */
    public void keepAway(int ticks) {
        untouchable = ticks;
    }

    /** Who threw it last, if it was thrown. */
    public @Nullable UUID thrower() {
        return thrower;
    }

    @Override
    protected void fly(ServerWorld world) {
        GaleballMatch game = Matches.byId(match()).orElse(null);
        if (match() != 0 && game == null) {
            discard();
            return;
        }
        throwerRest = Math.max(0, throwerRest - 1);
        untouchable = Math.max(0, untouchable - 1);
        Vec3d from = middle();
        Vec3d wanted = CinderFlight.step(getVelocity());
        if (isTouchingWater()) {
            wanted = wanted.multiply(0.9).add(0.0, 0.07, 0.0);
        }
        setVelocity(wanted);
        move(MovementType.SELF, wanted);
        bounce(wanted, middle().subtract(from));
        if (game != null) {
            game.cinderFlew(this, from);
        }
        if (!isRemoved() && untouchable == 0) {
            findTaker(world, from);
        }
    }

    private void bounce(Vec3d wanted, Vec3d moved) {
        boolean x = isStopped(wanted.x, moved.x);
        boolean y = isStopped(wanted.y, moved.y);
        boolean z = isStopped(wanted.z, moved.z);
        if (!x && !y && !z) {
            return;
        }
        double up = y ? Math.abs(wanted.y) < LYING_STILL ? 0.0 : -wanted.y * BOUNCE : wanted.y;
        double roll = y ? ROLL : 1.0;
        setVelocity((x ? -wanted.x * BOUNCE : wanted.x) * roll, up, (z ? -wanted.z * BOUNCE : wanted.z) * roll);
        double hit = Math.max(x ? Math.abs(wanted.x) : 0.0, Math.max(up != 0.0 && y ? Math.abs(wanted.y) : 0.0, z ? Math.abs(wanted.z) : 0.0));
        if (hit > 0.15) {
            THUD.playAt(getWorld(), middle());
        }
    }

    private static boolean isStopped(double wanted, double moved) {
        return Math.abs(wanted - moved) > 1.0E-5;
    }

    private void findTaker(ServerWorld world, Vec3d from) {
        Vec3d to = middle();
        Box path = new Box(from, to).expand(REACH_FLYING + 1.0);
        world.getEntitiesByClass(LivingEntity.class, path, body -> mayTake(body) && isTouched(body, from, to)).stream()
                .min(Comparator.comparingDouble(body -> body.getBoundingBox().getCenter().squaredDistanceTo(to)))
                .ifPresent(this::giveTo);
    }

    private boolean mayTake(LivingEntity body) {
        boolean plays = body instanceof ServerPlayerEntity player && !player.isSpectator() || body instanceof FlyerEntity;
        return plays && body.isAlive() && !(throwerRest > 0 && body.getUuid().equals(thrower));
    }

    private static boolean isTouched(LivingEntity body, Vec3d from, Vec3d to) {
        Box reach = body.getBoundingBox().expand(body.hasVehicle() ? REACH_FLYING : REACH_ON_FOOT);
        return reach.contains(to) || reach.contains(from) || reach.raycast(from, to).isPresent();
    }

    /** Whether somebody may have it. While a match goes on, only those who play in it do. */
    public boolean isFreeFor(LivingEntity taker) {
        return !isRemoved() && Matches.byId(match()).map(game -> game.mayTake(taker, this)).orElse(true);
    }

    /**
     * Hands it to somebody.
     *
     * @return whether they took it
     */
    public boolean giveTo(LivingEntity taker) {
        if (!isFreeFor(taker) || !Carrying.give(taker, asStack())) {
            return false;
        }
        CATCH.playOn(taker);
        discard();
        return true;
    }

    private ItemStack asStack() {
        ItemStack stack = new ItemStack(ModItems.CINDER);
        if (match() != 0) {
            stack.set(ModComponents.MATCH, match());
        }
        return stack;
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (player instanceof ServerPlayerEntity taker) {
            return giveTo(taker) ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        return ActionResult.SUCCESS;
    }

    /** A punch sends it off, wherever the one who hit it looks. */
    @Override
    public boolean damage(DamageSource source, float amount) {
        if (!(source.getAttacker() instanceof PlayerEntity player) || getWorld().isClient) {
            return false;
        }
        setVelocity(player.getRotationVector().multiply(KICK).add(0.0, 0.15, 0.0));
        velocityDirty = true;
        THUD.playAt(getWorld(), middle());
        return true;
    }

    @Override
    public boolean canHit() {
        return !isRemoved();
    }

    @Override
    public float getTargetingMargin() {
        return 0.35F;
    }

    @Override
    public ItemStack getPickBlockStack() {
        return new ItemStack(ModItems.CINDER);
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        untouchable = nbt.getInt("Untouchable");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Untouchable", untouchable);
    }
}
