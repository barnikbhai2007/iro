package com.wizardingcraft.entity.galeball;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.galeball.GaleballMatch;
import com.wizardingcraft.galeball.Matches;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The Straystar: a fallen star the size of a palm, that does not care for being caught. It streaks along smooth curves,
 * dawdles now and then, and bolts whenever somebody comes straight at it.
 */
public class StraystarEntity extends BallEntity {
    public static final float SIZE = 0.4F;
    /** Within so many blocks it can be heard and leaves sparks. */
    public static final double HEARING = 18.0;
    /** How far a hand reaches for it. */
    public static final double REACH = 2.5;

    private static final double SLOWEST = 0.6;
    private static final double FASTEST = 1.1;
    private static final double DAWDLES = 0.16;
    private static final double BOLTS = 1.7;
    private static final int BOLT_TICKS = 13;
    /** After it bolted it is out of breath for so long. That is the time to catch it. */
    private static final int TIRED_TICKS = 60;
    private static final double SEES = 10.0;
    /** The cosine of the angle within which somebody is coming straight at it, and how fast that has to be. */
    private static final double STRAIGHT = 0.93;
    private static final double RUSH = 0.42;
    private static final double ROAMS = 18.0;
    /** Players see it where it was a moment ago, and are given the benefit of that. */
    private static final int REMEMBERED_TICKS = 6;

    private static final SoundMix BOLT = SoundMix.of(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2F, 1.9F)
            .and(SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.4F, 1.9F);
    private static final SoundMix CAUGHT = SoundMix.of(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0F, 1.5F)
            .and(SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 1.2F, 1.2F)
            .and(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.2F, 1.2F);

    private final Deque<Vec3d> remembered = new ArrayDeque<>();
    private @Nullable Vec3d home;
    private @Nullable StarPath path;
    private double speed = SLOWEST;
    private double wantedSpeed = SLOWEST;
    private int changeIn;
    private int bolting;
    private int tired;

    public StraystarEntity(EntityType<? extends StraystarEntity> type, World world) {
        super(type, world);
        noClip = true;
        setNoGravity(true);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        // It looks the same whatever it does.
    }

    @Override
    protected void fly(ServerWorld world) {
        GaleballMatch game = Matches.byId(match()).orElse(null);
        if (match() != 0 && game == null) {
            discard();
            return;
        }
        if (home == null) {
            home = getPos();
        }
        if (path == null) {
            path = new StarPath(getPos(), getVelocity(), () -> somewhere(game));
        }
        changePace();
        watchOut(world, game);
        Vec3d next = path.advance(speed, () -> somewhere(game));
        setVelocity(next.subtract(getPos()));
        setPosition(next);
        remembered.addLast(next);
        while (remembered.size() > REMEMBERED_TICKS) {
            remembered.removeFirst();
        }
    }

    /** Somewhere it could fly to next: anywhere over the field, or near the place where it was let go. */
    private Vec3d somewhere(@Nullable GaleballMatch game) {
        if (game != null) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double outwards = Math.sqrt(random.nextDouble()) * 0.86;
            return game.field().at(Math.cos(angle) * outwards * 48.0, 3.0 + random.nextDouble() * 21.0, Math.sin(angle) * outwards * 28.0);
        }
        Vec3d stray = new Vec3d(random.nextDouble() - 0.5, (random.nextDouble() - 0.3) * 0.6, random.nextDouble() - 0.5).multiply(ROAMS * 2.0);
        Vec3d spot = (home == null ? getPos() : home).add(stray);
        return new Vec3d(spot.x, Math.max(spot.y, (home == null ? getY() : home.y) + 1.0), spot.z);
    }

    private void changePace() {
        bolting = Math.max(0, bolting - 1);
        tired = Math.max(0, tired - 1);
        if (--changeIn <= 0) {
            boolean dawdles = random.nextInt(5) == 0;
            wantedSpeed = dawdles ? DAWDLES : MathHelper.nextDouble(random, SLOWEST, FASTEST);
            changeIn = dawdles ? MathHelper.nextBetween(random, 14, 30) : MathHelper.nextBetween(random, 30, 70);
        }
        double wish = bolting > 0 ? BOLTS : tired > 0 ? wantedSpeed * 0.55 : wantedSpeed;
        speed += (wish - speed) * (bolting > 0 ? 0.5 : 0.12);
    }

    /** Whoever comes straight at it at full speed only sees it dart off to the side. */
    private void watchOut(ServerWorld world, @Nullable GaleballMatch game) {
        if (bolting > 0 || tired > 0) {
            return;
        }
        Vec3d here = middle();
        for (LivingEntity body : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(SEES), body -> body.getVehicle() instanceof BroomEntity && !body.isSpectator())) {
            Vec3d comes = speedOf(body);
            Vec3d way = here.subtract(body.getBoundingBox().getCenter());
            double distance = way.length();
            if (distance < SEES && distance > 0.5 && comes.length() > RUSH && comes.dotProduct(way) > STRAIGHT * comes.length() * distance) {
                bolt(game, comes);
                return;
            }
        }
    }

    private void bolt(@Nullable GaleballMatch game, Vec3d from) {
        bolting = BOLT_TICKS;
        tired = BOLT_TICKS + TIRED_TICKS;
        Vec3d side = from.crossProduct(new Vec3d(0.0, 1.0, 0.0)).normalize().multiply(random.nextBoolean() ? 1.0 : -1.0);
        Vec3d away = side.add(0.0, random.nextDouble() * 1.4 - 0.6, 0.0).normalize();
        Vec3d refuge = getPos().add(away.multiply(BOLTS * BOLT_TICKS * 0.8));
        boolean fits = game == null ? home == null || refuge.squaredDistanceTo(home) < ROAMS * ROAMS * 2.5 : game.field().outwards(refuge) < 0.95 && refuge.y > game.field().center().getY() + 2;
        boolean[] used = {!fits};
        path = new StarPath(getPos(), away, () -> {
            if (used[0]) {
                return somewhere(game);
            }
            used[0] = true;
            return refuge;
        });
        BOLT.playOn(this);
    }

    /** Whether somebody can close their hand around it. */
    public boolean isWithinReach(LivingEntity seeker) {
        Vec3d hand = seeker.getEyePos().add(0.0, -0.4, 0.0);
        double reach = REACH + SIZE / 2.0;
        if (middle().squaredDistanceTo(hand) <= reach * reach) {
            return true;
        }
        return seeker instanceof PlayerEntity && remembered.stream().anyMatch(place -> place.squaredDistanceTo(hand) <= reach * reach);
    }

    /**
     * Somebody closes their hand around it.
     *
     * @return whether they have it
     */
    public boolean catchBy(LivingEntity seeker) {
        if (isRemoved() || !isWithinReach(seeker)) {
            return false;
        }
        GaleballMatch game = Matches.byId(match()).orElse(null);
        if (game != null && !game.starCaught(seeker)) {
            return false;
        }
        ServerWorld world = (ServerWorld) getWorld();
        Vec3d at = middle();
        CAUGHT.playAt(world, at);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, at).colors(0xFFD24A, 0xFFF7D6).intensity(2.6F).ticks(18).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHOCKWAVE, at).colors(0xFFC23A, 0xFFF7D6).intensity(6.0F).ticks(18).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.LIGHT, at).intensity(1.0F).ticks(30).build());
        if (game == null && seeker instanceof ServerPlayerEntity player) {
            player.getInventory().offerOrDrop(new ItemStack(ModItems.STRAYSTAR));
        }
        discard();
        return true;
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (getWorld().isClient) {
            return ActionResult.SUCCESS;
        }
        return catchBy(player) ? ActionResult.SUCCESS : ActionResult.PASS;
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean canHit() {
        return !isRemoved();
    }

    @Override
    public float getTargetingMargin() {
        return 0.4F;
    }

    @Override
    public ItemStack getPickBlockStack() {
        return new ItemStack(ModItems.STRAYSTAR);
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        NbtList place = nbt.getList("Home", NbtElement.DOUBLE_TYPE);
        home = place.size() == 3 ? new Vec3d(place.getDouble(0), place.getDouble(1), place.getDouble(2)) : null;
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        if (home != null) {
            NbtList place = new NbtList();
            place.add(NbtDouble.of(home.x));
            place.add(NbtDouble.of(home.y));
            place.add(NbtDouble.of(home.z));
            nbt.put("Home", place);
        }
    }
}
