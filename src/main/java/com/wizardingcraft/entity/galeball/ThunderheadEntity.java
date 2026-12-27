package com.wizardingcraft.entity.galeball;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.galeball.Carrying;
import com.wizardingcraft.galeball.GaleballMatch;
import com.wizardingcraft.galeball.Matches;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * A Thunderhead: a small stormcloud with a temper. It stalks whoever flies, rumbles for a second, and strikes. A Storm
 * Paddle sends it off to somebody else.
 */
public class ThunderheadEntity extends BallEntity {
    /** What it is up to. */
    public enum Mood {
        /** It has just struck, or has just arrived, and drifts. */
        RESTS,
        /** It follows somebody. */
        STALKS,
        /** The warning, a second long. */
        RUMBLES,
        /** It strikes. */
        LUNGES,
        /** It was hit with a paddle and is on its way to somebody else. */
        BATTED;

        private static final Mood[] ALL = values();
    }

    public static final float SIZE = 1.1F;
    /** How long it warns before it strikes. */
    public static final int RUMBLE_TICKS = 20;

    private static final double SENSES = 56.0;
    private static final double STRIKES_FROM = 9.0;
    private static final double SLOWEST = 0.6;
    private static final double FASTEST = 1.15;
    private static final double LUNGE_SPEED = 1.75;
    private static final int LUNGE_TICKS = 16;
    private static final double BATTED_SPEED = 2.1;
    private static final int BATTED_TICKS = 44;
    private static final double TOUCH = 0.75;
    private static final double PUSH = 0.95;
    private static final double BATTED_PUSH = 1.35;
    private static final float DAMAGE = 3.0F;
    /** It never takes the last of anybody's health. */
    private static final float SPARES = 3.0F;
    private static final int LEAST_REST = 70;
    private static final int MOST_REST = 130;
    private static final int GIVES_UP_AFTER = 160;
    private static final float TURNS = 0.4F;
    private static final float STEEPEST = 50.0F;

    private static final int LIGHTNING = 0xFFF07A;
    private static final int PALE = 0xF4F8FF;

    private static final TrackedData<Byte> MOOD = DataTracker.registerData(ThunderheadEntity.class, TrackedDataHandlerRegistry.BYTE);
    private static final TrackedData<Integer> COLOR = DataTracker.registerData(ThunderheadEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private static final SoundMix WARNING = SoundMix.of(SoundEvents.ENTITY_BREEZE_CHARGE, 1.4F, 0.6F)
            .and(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.35F, 1.5F);
    private static final SoundMix LUNGE = SoundMix.of(SoundEvents.ENTITY_BREEZE_SHOOT, 1.6F, 0.7F)
            .and(SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 0.5F, 1.5F);
    private static final SoundMix STRIKE = SoundMix.of(SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 1.2F, 1.2F)
            .and(SoundEvents.ITEM_SHIELD_BLOCK, 0.9F, 0.6F)
            .and(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 0.9F, 0.8F);
    private static final SoundMix CRACK = SoundMix.of(SoundEvents.ITEM_MACE_SMASH_AIR, 1.0F, 1.2F)
            .and(SoundEvents.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, 0.6F, 1.6F)
            .and(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.2F, 1.5F)
            .and(SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 0.4F, 1.8F);

    private int moodTicks;
    private int restTicks = LEAST_REST;
    private @Nullable LivingEntity prey;
    private @Nullable LivingEntity lastVictim;
    private @Nullable LivingEntity batter;

    public ThunderheadEntity(EntityType<? extends ThunderheadEntity> type, World world) {
        super(type, world);
        setNoGravity(true);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(MOOD, (byte) Mood.RESTS.ordinal());
        builder.add(COLOR, LIGHTNING);
    }

    public Mood mood() {
        return Mood.ALL[MathHelper.clamp(dataTracker.get(MOOD), 0, Mood.ALL.length - 1)];
    }

    /** The colour of its lightning, or of the House that batted it. */
    public int color() {
        return dataTracker.get(COLOR);
    }

    /** How long it has been in this mood, in ticks, on whichever side asks. */
    public int moodTicks() {
        return moodTicks;
    }

    private void change(Mood mood) {
        dataTracker.set(MOOD, (byte) mood.ordinal());
        moodTicks = 0;
        if (mood != Mood.BATTED) {
            dataTracker.set(COLOR, LIGHTNING);
            batter = null;
        }
        if (mood == Mood.RESTS) {
            restTicks = MathHelper.nextBetween(random, LEAST_REST, MOST_REST);
            prey = null;
        }
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (MOOD.equals(data)) {
            moodTicks = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        moodTicks++;
    }

    /** Leaves everybody alone for so many ticks. */
    public void rest(int ticks) {
        change(Mood.RESTS);
        restTicks = ticks;
    }

    @Override
    protected void fly(ServerWorld world) {
        GaleballMatch game = Matches.byId(match()).orElse(null);
        if (match() != 0 && game == null) {
            discard();
            return;
        }
        if (prey != null && !isPrey(prey)) {
            prey = null;
        }
        switch (mood()) {
            case RESTS -> drift(world);
            case STALKS -> stalk(world);
            case RUMBLES -> rumble();
            case LUNGES -> lunge(world);
            case BATTED -> chaseRival(world);
        }
        if (game != null) {
            setVelocity(game.field().keepInside(middle(), getVelocity()));
        }
        face(prey != null ? bodyOf(prey).subtract(middle()) : getVelocity());
        Vec3d wanted = getVelocity();
        move(MovementType.SELF, wanted);
        if (horizontalCollision || verticalCollision) {
            setVelocity(horizontalCollision ? wanted.multiply(-0.5, 1.0, -0.5) : wanted.multiply(1.0, -0.5, 1.0));
        }
    }

    /** Turns its scowl to where it is going, or to whom. */
    private void face(Vec3d way) {
        if (way.horizontalLengthSquared() > 1.0E-4) {
            float yaw = (float) (MathHelper.atan2(-way.x, way.z) * MathHelper.DEGREES_PER_RADIAN);
            float pitch = (float) (-MathHelper.atan2(way.y, way.horizontalLength()) * MathHelper.DEGREES_PER_RADIAN);
            setYaw(MathHelper.wrapDegrees(getYaw() + MathHelper.wrapDegrees(yaw - getYaw()) * TURNS));
            setPitch(getPitch() + (MathHelper.clamp(pitch, -STEEPEST, STEEPEST) - getPitch()) * TURNS);
        }
    }

    private void drift(ServerWorld world) {
        double sway = (age + getId() * 40) * 0.05;
        Vec3d wish = new Vec3d(Math.sin(sway) * 0.12, Math.sin(sway * 1.7) * 0.05 + (isNearGround(world) ? 0.08 : 0.0), Math.cos(sway) * 0.12);
        setVelocity(getVelocity().lerp(wish, 0.08));
        if (moodTicks > restTicks) {
            prey = findPrey(world, null);
            if (prey != null) {
                change(Mood.STALKS);
            }
        }
    }

    private boolean isNearGround(ServerWorld world) {
        return !world.isSpaceEmpty(this, getBoundingBox().stretch(0.0, -4.0, 0.0));
    }

    private void stalk(ServerWorld world) {
        if (prey == null || moodTicks > GIVES_UP_AFTER) {
            rest(LEAST_REST / 2);
            return;
        }
        Vec3d way = bodyOf(prey).subtract(middle());
        double distance = way.length();
        double speed = MathHelper.clamp(speedOf(prey).length() * 0.92, SLOWEST, FASTEST);
        // It does not fly in a straight line, or it would be easy to shake off.
        Vec3d sway = new Vec3d(Math.sin(age * 0.21), Math.sin(age * 0.33) * 0.6, Math.cos(age * 0.17)).multiply(0.22);
        setVelocity(getVelocity().lerp(way.normalize().add(sway).multiply(speed), 0.14));
        if (distance < STRIKES_FROM && moodTicks > 12 && SpellTargeting.isExposed(this, middle(), prey)) {
            change(Mood.RUMBLES);
            WARNING.playOn(this);
        }
    }

    /** Keeps its distance and gathers itself, louder and louder. */
    private void rumble() {
        if (prey == null) {
            rest(LEAST_REST);
            return;
        }
        Vec3d away = middle().subtract(bodyOf(prey));
        Vec3d spot = bodyOf(prey).add(away.normalize().multiply(STRIKES_FROM * 0.8));
        Vec3d wish = speedOf(prey).add(spot.subtract(middle()).multiply(0.12));
        setVelocity(getVelocity().lerp(wish.lengthSquared() > FASTEST * FASTEST ? wish.normalize().multiply(FASTEST) : wish, 0.3));
        if (moodTicks % 4 == 0) {
            float share = (float) moodTicks / RUMBLE_TICKS;
            getWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_CREEPER_PRIMED, getSoundCategory(), 0.5F + 0.5F * share, 0.5F + 1.2F * share);
        }
        if (moodTicks >= RUMBLE_TICKS) {
            double ticks = away.length() / LUNGE_SPEED;
            Vec3d meets = bodyOf(prey).add(speedOf(prey).multiply(ticks * 0.9));
            setVelocity(meets.subtract(middle()).normalize().multiply(LUNGE_SPEED));
            change(Mood.LUNGES);
            LUNGE.playOn(this);
        }
    }

    private void lunge(ServerWorld world) {
        if (prey != null) {
            // Only a little, so that whoever turns in time gets away.
            home(prey, 0.07, LUNGE_SPEED);
        }
        if (strikeWhoeverIsHere(world, PUSH) || moodTicks > LUNGE_TICKS || horizontalCollision || verticalCollision) {
            rest(MathHelper.nextBetween(random, LEAST_REST, MOST_REST));
        }
    }

    private void chaseRival(ServerWorld world) {
        if (prey != null) {
            home(prey, 0.35, BATTED_SPEED);
        }
        if (strikeWhoeverIsHere(world, BATTED_PUSH) || moodTicks > BATTED_TICKS || horizontalCollision || verticalCollision) {
            rest(MathHelper.nextBetween(random, LEAST_REST, MOST_REST));
        }
    }

    private void home(LivingEntity target, double turn, double speed) {
        Vec3d way = bodyOf(target).add(speedOf(target).multiply(3.0)).subtract(middle()).normalize();
        setVelocity(getVelocity().normalize().lerp(way, turn).normalize().multiply(speed));
    }

    private static Vec3d bodyOf(LivingEntity somebody) {
        return somebody.getBoundingBox().getCenter();
    }

    /** Whoever flies, but nobody who only watches. */
    private boolean isPrey(LivingEntity body) {
        return body.isAlive() && !body.isSpectator() && body.getVehicle() instanceof BroomEntity && body.getWorld() == getWorld()
                && (match() == 0 || Matches.of(body).filter(game -> game.id() == match()).isPresent());
    }

    /** The closest flyer, but somebody else than last time if there is anybody. */
    private @Nullable LivingEntity findPrey(ServerWorld world, @Nullable LivingEntity notThese) {
        List<LivingEntity> flyers = world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(SENSES),
                body -> isPrey(body) && body != notThese && (notThese == null || !areFriends(notThese, body)));
        return flyers.stream()
                .min(Comparator.comparingDouble(body -> distanceTo(body) + (body == lastVictim ? 40.0 : 0.0) - (Carrying.has(body) ? 10.0 : 0.0)))
                .orElse(null);
    }

    private static boolean areFriends(LivingEntity one, LivingEntity other) {
        return Matches.areMates(one, other) || SpellTargeting.isFriend(one, other);
    }

    private boolean strikeWhoeverIsHere(ServerWorld world, double force) {
        Vec3d to = middle();
        Vec3d from = to.subtract(getVelocity());
        Box path = new Box(from, to).expand(3.0);
        for (LivingEntity body : world.getEntitiesByClass(LivingEntity.class, path, this::isPrey)) {
            Box reach = body.getBoundingBox().expand(TOUCH);
            boolean spared = body == batter || batter != null && areFriends(batter, body);
            if (!spared && (reach.contains(to) || reach.raycast(from, to).isPresent())) {
                strike(world, body, force);
                return true;
            }
        }
        return false;
    }

    private void strike(ServerWorld world, LivingEntity victim, double force) {
        lastVictim = victim;
        Vec3d push = getVelocity().normalize().multiply(force).add(0.0, 0.22, 0.0);
        Vec3d at = bodyOf(victim);
        if (victim.getVehicle() instanceof BroomEntity broom) {
            broom.knock(push);
        }
        Carrying.knockLoose(victim, push);
        if (victim.getHealth() > SPARES) {
            victim.damage(ModDamageTypes.source(ModDamageTypes.THUNDERCLAP, this, batter), DAMAGE);
        }
        STRIKE.playAt(world, at);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, at).colors(color(), PALE).intensity(1.3F).ticks(10).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SPARKS, at).target(at.add(push.multiply(4.0))).colors(color(), PALE).intensity(30.0F).ticks(14).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHAKE, at).intensity(0.7F).ticks(12).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.LIGHT, at).intensity(1.0F).ticks(8).build());
    }

    /**
     * Hits it with a paddle. It races off to the closest rival, or to where the one who hit it looks.
     *
     * @param color the colour it leaves behind on its way
     */
    public void bat(ServerWorld world, LivingEntity hitter, int color) {
        LivingEntity rival = findPrey(world, hitter);
        change(Mood.BATTED);
        batter = hitter;
        prey = rival;
        dataTracker.set(COLOR, color);
        Vec3d way = rival != null ? bodyOf(rival).subtract(middle()).normalize() : hitter.getRotationVector();
        setVelocity(way.multiply(BATTED_SPEED));
        velocityDirty = true;
        Vec3d at = middle();
        CRACK.playAt(world, at);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHOCKWAVE, at).colors(color, PALE).intensity(2.6F).ticks(9).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, at).colors(LIGHTNING, color).intensity(1.1F).ticks(8).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHAKE, at).intensity(0.35F).ticks(7).build());
    }

    /** Fists and arrows only make it angry. */
    @Override
    public boolean damage(DamageSource source, float amount) {
        if (getWorld().isClient || !(source.getAttacker() instanceof LivingEntity attacker)) {
            return false;
        }
        setVelocity(getVelocity().add(middle().subtract(bodyOf(attacker)).normalize().multiply(0.4)));
        velocityDirty = true;
        getWorld().playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_BREEZE_DEFLECT, getSoundCategory(), 1.0F, 0.8F);
        if (mood() == Mood.RESTS && isPrey(attacker)) {
            prey = attacker;
            change(Mood.STALKS);
        }
        return !(attacker instanceof ServerPlayerEntity player && player.isCreative() && removeWithEmptyHand(player));
    }

    /** A creative player can get rid of a stray one: sneak and hit it. */
    private boolean removeWithEmptyHand(ServerPlayerEntity player) {
        if (match() == 0 && player.isSneaking() && player.getMainHandStack().isEmpty()) {
            discard();
            return true;
        }
        return false;
    }

    @Override
    public boolean canHit() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        restTicks = Math.max(LEAST_REST, nbt.getInt("Rest"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Rest", restTicks);
    }

    /** Whether somebody hit it with a paddle and it is still on its way. */
    public boolean isBattedBy(Entity somebody) {
        return batter == somebody;
    }
}
