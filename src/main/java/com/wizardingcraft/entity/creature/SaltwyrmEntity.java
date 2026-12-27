package com.wizardingcraft.entity.creature;

import com.wizardingcraft.advancement.Deed;
import com.wizardingcraft.item.artifact.FogweaveMantleItem;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import com.wizardingcraft.spell.effect.MirrorwardSpell;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A long serpent of brine and salt crystal. This entity is its head. It circles, lunges, swims through the
 * ground and comes up below people, and turns whoever meets its eye to salt, unless they hold up a mirror.
 */
public class SaltwyrmEntity extends HostileEntity {
    /** What it is up to. */
    public enum Mood {
        /** Winds around its prey at a distance. */
        CIRCLES(0.35F),
        /** Rears up before it lunges. */
        REARS(1.0F),
        LUNGES(0.1F),
        /** Its fins open and its eyes light up: look away now. */
        WARNS(1.0F),
        STARES(1.0F),
        /** Under the ground. */
        BURROWS(0.0F),
        /** Out of the ground again, in a high arc. */
        LEAPS(0.0F),
        /** It has seen itself in a mirror. */
        DAZED(0.0F);

        private final float rise;

        Mood(float rise) {
            this.rise = rise;
        }

        /** Whether its head is high above the ground. */
        public boolean isTall() {
            return rise > 0.9F;
        }
    }

    public static final int PIECES = 14;
    /** Blocks between the middles of two pieces, and from the head to the first of them. */
    public static final double APART = 1.12;
    private static final double NECK = 0.95;
    /** Blocks that its head is above its feet when it rears up. */
    public static final double TALLEST = 1.9;

    private static final TrackedData<Byte> MOOD = DataTracker.registerData(SaltwyrmEntity.class, TrackedDataHandlerRegistry.BYTE);

    private static final EntityDimensions TALL = EntityDimensions.changing(1.5F, 3.2F).withEyeHeight(2.7F);

    private static final double GRAVITY = 0.09;
    private static final double SLITHER = 0.33;
    private static final double CIRCLE = 9.0;
    private static final float SWAY = 32.0F;
    private static final float SWAY_SPEED = 0.17F;
    /** Slower than this it is not going anywhere, and its neck swings round with its head. */
    private static final double STANDS = 0.1;

    private static final int REAR_TICKS = 22;
    private static final int LUNGE_TICKS = 15;
    private static final double LUNGE_SPEED = 0.98;
    private static final float LUNGE_DAMAGE = 11.0F;
    private static final int VENOM_TICKS = 110;

    private static final int WARN_TICKS = 36;
    private static final int STARE_TICKS = 50;
    private static final double GAZE_REACH = 26.0;
    /** Cosine of the angle within which somebody is looking at it. */
    private static final double MEETS_EYE = 0.84;
    private static final int LOOKED_TOO_LONG = 24;
    private static final int SALTED_TICKS = 70;
    private static final int DAZED_TICKS = 80;
    private static final float DAZED_WEAKNESS = 1.6F;

    /** So far below the ground it burrows. */
    public static final double DEPTH = 3.6;
    private static final int LONGEST_BURROW = 70;
    private static final double LEAP_SPEED = 1.15;
    private static final double LEAP_REACH = 2.8;
    private static final float LEAP_DAMAGE = 9.0F;

    private static final int DEATH_TICKS = 78;

    private static final int SALT = 0xFFD9E4;
    private static final int BRINE = 0x46B2C0;
    private static final int AMBER = 0xFFC95A;

    private static final SoundMix HISS = SoundMix.of(SoundEvents.ENTITY_RAVAGER_ROAR, 1.6F, 1.5F).and(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.9F, 0.5F);
    private static final SoundMix DASH = SoundMix.of(SoundEvents.ENTITY_RAVAGER_ATTACK, 1.6F, 0.7F).and(SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1.0F, 0.6F);
    private static final SoundMix BITE = SoundMix.of(SoundEvents.ENTITY_EVOKER_FANGS_ATTACK, 1.2F, 0.7F).and(SoundEvents.ENTITY_PHANTOM_BITE, 1.4F, 0.6F);
    private static final SoundMix WARNING = SoundMix.of(SoundEvents.BLOCK_CONDUIT_ACTIVATE, 2.0F, 0.6F).and(SoundEvents.ENTITY_RAVAGER_STUNNED, 1.0F, 0.6F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 2.0F, 0.5F);
    private static final SoundMix CRUST = SoundMix.of(SoundEvents.BLOCK_CALCITE_PLACE, 1.6F, 0.7F).and(SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, 1.4F, 0.6F)
            .and(SoundEvents.ENTITY_PLAYER_HURT_FREEZE, 0.8F, 0.6F);
    private static final SoundMix MIRRORED = SoundMix.of(SoundEvents.ENTITY_RAVAGER_STUNNED, 2.0F, 1.3F).and(SoundEvents.BLOCK_GLASS_BREAK, 1.6F, 0.6F)
            .and(SoundEvents.BLOCK_BELL_RESONATE, 1.6F, 0.7F);
    private static final SoundMix SINKS = SoundMix.of(SoundEvents.ENTITY_WARDEN_DIG, 1.4F, 1.1F).and(SoundEvents.BLOCK_GRAVEL_BREAK, 1.6F, 0.5F);
    private static final SoundMix RUMBLE = SoundMix.of(SoundEvents.BLOCK_ROOTED_DIRT_BREAK, 1.3F, 0.5F).and(SoundEvents.ENTITY_WARDEN_STEP, 1.2F, 0.7F);
    private static final SoundMix ERUPTS = SoundMix.of(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1.2F, 0.7F).and(SoundEvents.ENTITY_WARDEN_EMERGE, 1.2F, 1.4F)
            .and(SoundEvents.ENTITY_RAVAGER_ROAR, 1.4F, 1.2F);
    private static final SoundMix SHATTERS = SoundMix.of(SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 1.6F, 0.6F).and(SoundEvents.BLOCK_CALCITE_BREAK, 1.6F, 0.6F);

    private final ServerBossBar bossBar = new ServerBossBar(getDisplayName(), BossBar.Color.BLUE, BossBar.Style.NOTCHED_12);
    private final WyrmTrail trail = new WyrmTrail(NECK + PIECES * APART + 1.0);
    private Vec3d @Nullable [] pieces;
    private Vec3d @Nullable [] previousPieces;
    private float faced;

    /** Only on the server. */
    private final List<SaltwyrmSegmentEntity> body = new ArrayList<>();

    private int moodTicks;
    private int circlesFor = 60;
    private int turning = 1;
    private Mood last = Mood.LEAPS;
    private Vec3d lungeAt = Vec3d.ZERO;
    private final Set<UUID> bitten = new HashSet<>();
    private final Map<UUID, Integer> looking = new HashMap<>();
    private final Set<UUID> salted = new HashSet<>();

    private float rise;
    private float previousRise;
    /** On the client, from 0, with its fins folded, to 1. */
    private float frill;
    private float previousFrill;

    public SaltwyrmEntity(EntityType<? extends SaltwyrmEntity> type, World world) {
        super(type, world);
        experiencePoints = 120;
        ignoreCameraFrustum = true;
    }

    public static DefaultAttributeContainer.Builder createSaltwyrmAttributes() {
        return createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 260.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_ARMOR, 8.0).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0).add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.6);
    }

    @Override
    protected void initGoals() {
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, false));
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MOOD, (byte) Mood.CIRCLES.ordinal());
    }

    public Mood mood() {
        return Mood.values()[MathHelper.clamp(dataTracker.get(MOOD), 0, Mood.values().length - 1)];
    }

    /** Ticks since its mood changed, on both sides. */
    public int moodTicks() {
        return moodTicks;
    }

    public void turn(Mood mood) {
        last = mood() == Mood.CIRCLES ? last : mood();
        dataTracker.set(MOOD, (byte) mood.ordinal());
        moodTicks = 0;
    }

    public boolean isUnderground() {
        return mood() == Mood.BURROWS && moodTicks > 12;
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (MOOD.equals(data)) {
            moodTicks = 0;
            calculateDimensions();
        }
    }

    @Override
    protected EntityDimensions getBaseDimensions(EntityPose pose) {
        return mood().isTall() ? TALL : super.getBaseDimensions(pose);
    }

    // Its body.

    /** Where a piece of its body is, at its feet. */
    public Vec3d piece(int index, float tickDelta) {
        if (pieces == null || previousPieces == null) {
            return getPos();
        }
        return previousPieces[index].lerp(pieces[index], tickDelta);
    }

    /** How high its head is above its feet, in blocks. */
    public double rise(float tickDelta) {
        return TALLEST * MathHelper.lerp(tickDelta, previousRise, rise);
    }

    /** How wide its fins are open, from 0 to 1. */
    public float frill(float tickDelta) {
        return MathHelper.lerp(tickDelta, previousFrill, frill);
    }

    private void dragBody() {
        if (trail.isEmpty()) {
            trail.stretch(getPos(), Vec3d.fromPolar(0.0F, getYaw()).multiply(-1.0));
            faced = getYaw();
        }
        float turned = MathHelper.wrapDegrees(getYaw() - faced) * (float) MathHelper.clamp(1.0 - Math.hypot(getX() - prevX, getZ() - prevZ) / STANDS, 0.0, 1.0);
        faced = getYaw();
        if (Math.abs(turned) > 0.1F && mood().isTall()) {
            trail.turn(turned, this::surfaceAt);
        }
        trail.follow(getPos());
        if (mood() != Mood.BURROWS) {
            trail.settle(0.32, this::groundBelow);
        }
        previousPieces = pieces;
        pieces = trail.pieces(PIECES, NECK, APART);
        if (previousPieces == null) {
            previousPieces = pieces;
        }
    }

    /** What was pushed into a slope lies on top of it, if that is no higher than its neck can reach. */
    private double surfaceAt(Vec3d place) {
        for (int up = 0; up <= 2; up++) {
            BlockPos pos = BlockPos.ofFloored(place.x, place.y + up + 0.05, place.z);
            if (getWorld().getBlockState(pos).getCollisionShape(getWorld(), pos).isEmpty()) {
                return up == 0 ? place.y : pos.getY();
            }
        }
        return place.y;
    }

    /** Only what is in free air falls. Pieces in the ground are on their way through it. */
    private double groundBelow(Vec3d place) {
        BlockPos pos = BlockPos.ofFloored(place.x, place.y + 0.05, place.z);
        if (!getWorld().getBlockState(pos).getCollisionShape(getWorld(), pos).isEmpty()) {
            return place.y;
        }
        BlockPos below = pos.down();
        double top = getWorld().getBlockState(below).getCollisionShape(getWorld(), below).getMax(Direction.Axis.Y);
        return top > 0.0 ? below.getY() + top : place.y - 1.0;
    }

    @Override
    public void tick() {
        super.tick();
        moodTicks++;
        previousRise = rise;
        rise += (mood().rise * (isDead() ? 0.0F : 1.0F) - rise) * 0.17F;
        previousFrill = frill;
        frill += ((mood() == Mood.WARNS || mood() == Mood.STARES || mood() == Mood.REARS ? 1.0F : 0.0F) - frill) * 0.2F;
        dragBody();
        if (getWorld() instanceof ServerWorld world && !isRemoved()) {
            carryBody(world);
        }
    }

    /** What can be hit goes along with what can be seen. A piece that got lost is made anew. */
    private void carryBody(ServerWorld world) {
        if (body.size() < PIECES || body.stream().anyMatch(Entity::isRemoved)) {
            dropBody();
            for (int i = 0; i < PIECES; i++) {
                SaltwyrmSegmentEntity segment = new SaltwyrmSegmentEntity(ModEntities.SALTWYRM_SEGMENT, world);
                segment.belongTo(this, i);
                segment.setPosition(piece(i, 1.0F));
                world.spawnEntity(segment);
                body.add(segment);
            }
        }
        for (int i = 0; i < PIECES; i++) {
            body.get(i).setPosition(piece(i, 1.0F));
        }
    }

    private void dropBody() {
        body.forEach(Entity::discard);
        body.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        dropBody();
    }

    // What it does.

    @Override
    protected void mobTick() {
        super.mobTick();
        ServerWorld world = (ServerWorld) getWorld();
        bossBar.setPercent(getHealth() / getMaxHealth());
        LivingEntity prey = getTarget();
        noClip = mood() == Mood.BURROWS;
        if (prey == null || !prey.isAlive()) {
            if (mood() != Mood.CIRCLES && mood() != Mood.LEAPS && mood() != Mood.DAZED && isFree()) {
                turn(Mood.CIRCLES);
            }
        }
        switch (mood()) {
            case CIRCLES -> circle(prey);
            case REARS -> rear(prey);
            case LUNGES -> lunge(world, prey);
            case WARNS -> warn(prey);
            case STARES -> stare(world, prey);
            case BURROWS -> burrow(world, prey);
            case LEAPS -> leap(world);
            case DAZED -> {
                halt();
                if (moodTicks > DAZED_TICKS) {
                    turn(Mood.CIRCLES);
                }
            }
        }
    }

    private boolean isEager() {
        return getHealth() < getMaxHealth() * 0.5F;
    }

    private void circle(@Nullable LivingEntity prey) {
        if (prey == null) {
            // Nobody there: it winds slowly in place.
            slither(SLITHER * 0.4, getYaw() + 14.0F * turning, 3.0F);
            if (moodTicks % 140 == 0) {
                turning = -turning;
            }
            return;
        }
        Vec3d out = getPos().subtract(prey.getPos()).multiply(1.0, 0.0, 1.0);
        double distance = out.length();
        out = distance < 1.0E-3 ? new Vec3d(1.0, 0.0, 0.0) : out.multiply(1.0 / distance);
        Vec3d along = new Vec3d(-out.z * turning, 0.0, out.x * turning);
        Vec3d heading = along.add(out.multiply(MathHelper.clamp((CIRCLE - distance) / 4.0, -1.6, 1.2)));
        slither(distance > CIRCLE * 2.0 ? SLITHER * 1.5 : SLITHER, yawOf(heading), 9.0F);
        getLookControl().lookAt(prey, 20.0F, 40.0F);
        if (moodTicks > circlesFor && isOnGround() && distance < CIRCLE * 2.2) {
            circlesFor = (isEager() ? 30 : 55) + random.nextInt(35);
            turning = random.nextBoolean() ? 1 : -1;
            decide(prey, distance);
        }
    }

    /** Never the same thing twice in a row. */
    private void decide(LivingEntity prey, double distance) {
        float dice = random.nextFloat();
        Mood next = dice < 0.45F ? Mood.REARS : dice < 0.75F ? Mood.WARNS : Mood.BURROWS;
        if (next == Mood.WARNS && last == Mood.STARES || next == Mood.BURROWS && last == Mood.LEAPS || next == Mood.REARS && distance > CIRCLE * 1.6) {
            next = last == Mood.LUNGES ? Mood.WARNS : distance > CIRCLE * 1.6 ? Mood.BURROWS : Mood.REARS;
        }
        turn(next);
        switch (next) {
            case REARS -> HISS.playOn(this);
            case WARNS -> warnEverybody(prey);
            case BURROWS -> SINKS.playOn(this);
            default -> throw new IllegalStateException("It cannot begin with " + next);
        }
    }

    private void rear(@Nullable LivingEntity prey) {
        halt();
        if (prey != null) {
            face(prey.getPos(), 14.0F);
            lungeAt = prey.getPos().add(prey.getVelocity().multiply(3.0, 0.0, 3.0));
        }
        if (moodTicks > REAR_TICKS) {
            bitten.clear();
            face(lungeAt, 180.0F);
            DASH.playOn(this);
            turn(Mood.LUNGES);
        }
    }

    private void lunge(ServerWorld world, @Nullable LivingEntity prey) {
        float turn = getYaw() * MathHelper.RADIANS_PER_DEGREE;
        double speed = LUNGE_SPEED * (1.0 - 0.6 * Math.max(0, moodTicks - LUNGE_TICKS + 5) / 5.0);
        setVelocity(-MathHelper.sin(turn) * speed, isOnGround() ? -GRAVITY : getVelocity().y - GRAVITY, MathHelper.cos(turn) * speed);
        if (horizontalCollision) {
            setVelocity(getVelocity().x, 0.4, getVelocity().z);
        }
        for (LivingEntity victim : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(0.9, 0.5, 0.9), this::isPrey)) {
            if (bitten.add(victim.getUuid()) && victim.damage(ModDamageTypes.source(ModDamageTypes.FANG, this, this), LUNGE_DAMAGE)) {
                BITE.playOn(victim);
                victim.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, VENOM_TICKS, 1), this);
                victim.takeKnockback(1.0, MathHelper.sin(turn), -MathHelper.cos(turn));
                victim.velocityModified = true;
                SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.DRIPS, VfxPoint.on(victim, victim.getHeight() * 0.6)).colors(0x9BE45C, 0x2B6E14)
                        .effectId(SpellVfx.lastingId(victim, VfxType.DRIPS)).ticks(VENOM_TICKS).build());
            }
        }
        if (moodTicks % 2 == 0) {
            dust(world, getPos(), 5);
        }
        if (moodTicks > LUNGE_TICKS) {
            turn(Mood.CIRCLES);
        }
    }

    private boolean isPrey(LivingEntity victim) {
        return victim != this && victim.isAlive() && !(victim instanceof PlayerEntity player && (player.isCreative() || player.isSpectator()))
                && !(victim instanceof SaltwyrmEntity) && !(victim instanceof HostileEntity && victim != getTarget());
    }

    // Its stare.

    private void warnEverybody(LivingEntity prey) {
        WARNING.playOn(this);
        looking.clear();
        salted.clear();
        ServerWorld world = (ServerWorld) getWorld();
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.DIM, getPos()).colors(BRINE, SALT).intensity(0.5F).ticks(WARN_TICKS + STARE_TICKS).build());
        for (ServerPlayerEntity player : world.getPlayers(player -> player.isInRange(this, GAZE_REACH))) {
            player.sendMessage(Text.translatable("message.wizardingcraft.saltwyrm.look_away").withColor(AMBER), true);
        }
        face(prey.getPos(), 40.0F);
    }

    private void warn(@Nullable LivingEntity prey) {
        halt();
        if (prey != null) {
            face(prey.getPos(), 8.0F);
        }
        if (moodTicks > WARN_TICKS) {
            turn(Mood.STARES);
        }
    }

    private Vec3d eyes() {
        return getPos().add(0.0, TALLEST + 0.75, 0.0);
    }

    private void stare(ServerWorld world, @Nullable LivingEntity prey) {
        halt();
        if (prey != null) {
            face(prey.getPos(), 5.0F);
        }
        Vec3d eyes = eyes();
        for (ServerPlayerEntity player : world.getPlayers(player -> player.isInRange(this, GAZE_REACH) && isPrey(player) && !FogweaveMantleItem.hides(player))) {
            Vec3d toEyes = eyes.subtract(player.getEyePos()).normalize();
            boolean meets = player.getRotationVec(1.0F).dotProduct(toEyes) > MEETS_EYE && getVisibilityCache().canSee(player);
            if (meets && moodTicks % 4 == 0 && MirrorwardSpell.turnsAside(player, eyes)) {
                seeItself(world, player);
                return;
            }
            int ticks = meets ? looking.merge(player.getUuid(), 1, Integer::sum) : looking.merge(player.getUuid(), -2, (now, less) -> Math.max(0, now + less));
            if (meets && ticks % 6 == 1) {
                SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SPARKS, eyes).target(player.getEyePos().subtract(0.0, 0.3, 0.0)).colors(AMBER, SALT).intensity(6.0F).ticks(10).build());
                world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_CALCITE_STEP, getSoundCategory(), 1.2F, 0.5F + ticks * 0.03F);
            }
            if (ticks >= LOOKED_TOO_LONG && salted.add(player.getUuid())) {
                crust(world, player);
            }
        }
        if (moodTicks > STARE_TICKS) {
            turn(salted.isEmpty() ? Mood.CIRCLES : Mood.REARS);
            if (!salted.isEmpty()) {
                HISS.playOn(this);
            }
        }
    }

    private void crust(ServerWorld world, LivingEntity victim) {
        CRUST.playOn(victim);
        victim.addStatusEffect(new StatusEffectInstance(ModStatusEffects.SALTED, SALTED_TICKS), this);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.ICE, VfxPoint.on(victim, 0.0)).target(victim.getPos().add(0.0, victim.getHeight(), 0.0)).colors(SALT, 0xFFFFFF)
                .effectId(SpellVfx.lastingId(victim, VfxType.ICE)).intensity(victim.getWidth() * 0.5F + 0.22F).ticks(SALTED_TICKS).build());
    }

    private void seeItself(ServerWorld world, ServerPlayerEntity player) {
        MIRRORED.playOn(this);
        turn(Mood.DAZED);
        Deed.MIRRORED_STARE.by(player);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BEAM, player.getEyePos()).target(eyes()).colors(AMBER, SALT).intensity(0.7F).ticks(14).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, eyes()).colors(SALT, 0xFFFFFF).intensity(1.6F).ticks(18).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.STARS, VfxPoint.on(this, 2.0)).colors(0xFFD84D, 0xFFF6C8)
                .effectId(SpellVfx.lastingId(this, VfxType.STARS)).intensity(1.3F).ticks(DAZED_TICKS).build());
        damage(ModDamageTypes.source(ModDamageTypes.BOLT, player, player), 12.0F);
        player.sendMessage(Text.translatable("message.wizardingcraft.saltwyrm.mirrored").withColor(AMBER), true);
    }

    // Through the ground.

    /** The height of the ground at a place, looked for from a little above it. */
    private double surfaceAt(double x, double y, double z) {
        HitResult ground = getWorld().raycast(new RaycastContext(new Vec3d(x, y + 4.0, z), new Vec3d(x, y - 14.0, z), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
        return ground.getType() == HitResult.Type.MISS ? y : ground.getPos().y;
    }

    private void burrow(ServerWorld world, @Nullable LivingEntity prey) {
        Vec3d to = prey == null ? getPos() : prey.getPos();
        double surface = surfaceAt(getX(), to.y, getZ());
        Vec3d way = to.subtract(getPos()).multiply(1.0, 0.0, 1.0);
        double distance = way.length();
        setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), yawOf(way), 16.0F));
        float turn = getYaw() * MathHelper.RADIANS_PER_DEGREE;
        double speed = moodTicks < 12 ? 0.3 : Math.min(0.62, distance * 0.3);
        setVelocity(-MathHelper.sin(turn) * speed, MathHelper.clamp(surface - DEPTH - getY(), -0.42, 0.42), MathHelper.cos(turn) * speed);
        if (moodTicks % 2 == 0) {
            dust(world, new Vec3d(getX(), surface, getZ()), moodTicks < 14 ? 14 : 8);
        }
        if (moodTicks % 6 == 0) {
            RUMBLE.playAt(world, new Vec3d(getX(), surface, getZ()));
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHAKE, new Vec3d(getX(), surface, getZ())).intensity(0.18F).ticks(8).build());
        }
        if (moodTicks > 30 && distance < 1.4 || moodTicks > LONGEST_BURROW) {
            erupt(world, new Vec3d(getX(), surface, getZ()));
        }
    }

    private void erupt(ServerWorld world, Vec3d hole) {
        setPosition(hole.x, hole.y - 0.4, hole.z);
        float turn = getYaw() * MathHelper.RADIANS_PER_DEGREE;
        setVelocity(-MathHelper.sin(turn) * 0.3, LEAP_SPEED, MathHelper.cos(turn) * 0.3);
        turn(Mood.LEAPS);
        ERUPTS.playAt(world, hole);
        dust(world, hole, 60);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHOCKWAVE, hole.add(0.0, 0.1, 0.0)).colors(SALT, BRINE).intensity(5.5F).ticks(16).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHAKE, hole).intensity(0.7F).ticks(16).build());
        for (LivingEntity victim : world.getEntitiesByClass(LivingEntity.class, new Box(hole, hole).expand(LEAP_REACH, 2.4, LEAP_REACH), this::isPrey)) {
            victim.damage(ModDamageTypes.source(ModDamageTypes.FANG, this, this), LEAP_DAMAGE);
            victim.addVelocity(0.0, 0.85, 0.0);
            victim.velocityModified = true;
        }
    }

    private void leap(ServerWorld world) {
        setVelocity(getVelocity().x, getVelocity().y - GRAVITY, getVelocity().z);
        if (moodTicks > 6 && isOnGround() || moodTicks > 60) {
            dust(world, getPos(), 24);
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHAKE, getPos()).intensity(0.35F).ticks(10).build());
            world.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_GOAT_HORN_BREAK, getSoundCategory(), 1.6F, 0.5F);
            turn(Mood.CIRCLES);
        }
    }

    private boolean isFree() {
        return getWorld().isSpaceEmpty(this, getBoundingBox().contract(0.1));
    }

    private void dust(ServerWorld world, Vec3d at, int amount) {
        BlockState ground = world.getBlockState(BlockPos.ofFloored(at.x, at.y - 0.3, at.z));
        if (!ground.isAir()) {
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, ground), at.x, at.y + 0.2, at.z, amount, 0.8, 0.2, 0.8, 0.15);
        }
    }

    // How it moves.

    private static float yawOf(Vec3d direction) {
        return (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
    }

    /** @param most how far it can turn in one tick, in degrees */
    private void face(Vec3d at, float most) {
        float yaw = MathHelper.stepUnwrappedAngleTowards(getYaw(), yawOf(at.subtract(getPos())), most);
        setYaw(yaw);
        setHeadYaw(yaw);
        setPitch((float) -Math.toDegrees(Math.atan2(at.y + 1.0 - (getY() + rise(1.0F)), at.subtract(getPos()).horizontalLength())));
    }

    private void halt() {
        setVelocity(getVelocity().x * 0.6, isTouchingWater() ? 0.0 : getVelocity().y - GRAVITY, getVelocity().z * 0.6);
    }

    /** Moves the way snakes do: never straight ahead, but always swinging from side to side. */
    private void slither(double speed, float towards, float most) {
        setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), towards + SWAY * MathHelper.cos(age * SWAY_SPEED), most));
        float turn = getYaw() * MathHelper.RADIANS_PER_DEGREE;
        double y = getVelocity().y - GRAVITY;
        if (isTouchingWater()) {
            y = MathHelper.clamp((getTarget() == null ? getY() : getTarget().getY()) - getY(), -0.12, 0.12) + (isSubmergedInWater() ? 0.03 : 0.0);
        } else if (horizontalCollision) {
            y = 0.34;
        } else if (isOnGround()) {
            y = -GRAVITY;
        }
        setVelocity(-MathHelper.sin(turn) * speed, y, MathHelper.cos(turn) * speed);
    }

    /** All of its movement is worked out above, so nothing here slows it down or pulls at it. */
    @Override
    public void travel(Vec3d input) {
        if (isLogicalSideForUpdatingMovement()) {
            if (isDead()) {
                halt();
            }
            move(MovementType.SELF, getVelocity());
        }
        updateLimbs(false);
    }

    @Override
    protected void fall(double heightDifference, boolean onGround, BlockState state, BlockPos landedPosition) {
        fallDistance = 0.0F;
    }

    @Override
    public int getMaxHeadRotation() {
        return 60;
    }

    @Override
    public int getMaxLookYawChange() {
        return 14;
    }

    // Blows.

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.isIn(DamageTypeTags.IS_FALL) || source.isIn(DamageTypeTags.IS_DROWNING) || source.isOf(DamageTypes.IN_WALL) || source.isOf(DamageTypes.CRAMMING)
                || isUnderground() && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return super.damage(source, mood() == Mood.DAZED ? amount * DAZED_WEAKNESS : amount);
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        noClip = false;
        if (getWorld() instanceof ServerWorld world) {
            MIRRORED.playOn(this);
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.DIM, getPos()).colors(BRINE, SALT).intensity(0.4F).ticks(DEATH_TICKS).build());
        }
    }

    /** It turns to salt from the tail forward, piece by piece. */
    @Override
    protected void updatePostDeath() {
        deathTime++;
        if (!(getWorld() instanceof ServerWorld world)) {
            return;
        }
        int crumbled = crumbled(0.0F);
        if (crumbled > crumbled(-1.0F) && crumbled <= PIECES) {
            burst(world, piece(PIECES - crumbled, 1.0F).add(0.0, 0.6, 0.0), 0.9F);
        }
        if (deathTime >= DEATH_TICKS && !isRemoved()) {
            burst(world, getPos().add(0.0, 0.8, 0.0), 2.0F);
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHOCKWAVE, getPos().add(0.0, 0.2, 0.0)).colors(SALT, BRINE).intensity(7.0F).ticks(20).build());
            remove(Entity.RemovalReason.KILLED);
        }
    }

    private static void burst(ServerWorld world, Vec3d at, float size) {
        SHATTERS.playAt(world, at);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.UNLATCH, at).colors(SALT, 0xFFFFFF).intensity(size).ticks(16).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, at).colors(SALT, BRINE).intensity(size).ticks(14).build());
    }

    /** How many pieces are gone already, counted from the tail. */
    public int crumbled(float tickDelta) {
        return !isDead() ? 0 : MathHelper.clamp((int) ((deathTime + tickDelta) / (DEATH_TICKS - 8.0F) * (PIECES + 1)), 0, PIECES);
    }

    // The rest.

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

    /** All of it, so that the tail is still drawn when the head is out of sight. */
    @Override
    public Box getVisibilityBoundingBox() {
        Box all = getBoundingBox().expand(1.5);
        if (pieces != null) {
            for (Vec3d piece : pieces) {
                all = all.union(new Box(piece, piece).expand(1.5));
            }
        }
        return all;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluids() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_TURTLE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_RAVAGER_DEATH;
    }

    @Override
    public float getSoundPitch() {
        return 0.55F + 0.1F * random.nextFloat();
    }

    @Override
    protected float getSoundVolume() {
        return 1.6F;
    }
}
