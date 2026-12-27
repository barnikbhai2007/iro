package com.wizardingcraft.entity.galeball;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.galeball.GaleballMatch;
import com.wizardingcraft.galeball.MatchPhase;
import com.wizardingcraft.galeball.Matches;
import com.wizardingcraft.galeball.Position;
import com.wizardingcraft.galeball.ai.Pilot;
import com.wizardingcraft.house.House;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** A computer player on a broom. They belong to one match, and leave with it. */
public class FlyerEntity extends MobEntity {
    /** How many different faces, and names to go with them, each House has. */
    public static final int FACES = 5;

    private static final TrackedData<Byte> HOUSE = DataTracker.registerData(FlyerEntity.class, TrackedDataHandlerRegistry.BYTE);
    private static final TrackedData<Byte> FACE = DataTracker.registerData(FlyerEntity.class, TrackedDataHandlerRegistry.BYTE);
    private static final TrackedData<Byte> POSITION = DataTracker.registerData(FlyerEntity.class, TrackedDataHandlerRegistry.BYTE);

    private static final double ELBOW_ROOM = 2.3;
    private static final double GIVES_WAY = 0.16;

    private int match;
    private @Nullable Pilot pilot;

    public FlyerEntity(EntityType<? extends FlyerEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(HOUSE, (byte) 0);
        builder.add(FACE, (byte) 0);
        builder.add(POSITION, (byte) 0);
    }

    /** Signs them on for a match. */
    public void sign(int match, House house, Position position, int face) {
        this.match = match;
        dataTracker.set(HOUSE, (byte) house.ordinal());
        dataTracker.set(FACE, (byte) face);
        dataTracker.set(POSITION, (byte) position.ordinal());
        setCustomName(Text.translatable("galeball.wizardingcraft.name." + (house.ordinal() * FACES + face + 1)).withColor(house.lightColor()));
        pilot = Pilot.of(this, position);
    }

    public int match() {
        return match;
    }

    public House house() {
        return House.values()[MathHelper.clamp(dataTracker.get(HOUSE), 0, House.values().length - 1)];
    }

    public int face() {
        return MathHelper.clamp(dataTracker.get(FACE), 0, FACES - 1);
    }

    public Position position() {
        return Position.values()[MathHelper.clamp(dataTracker.get(POSITION), 0, Position.values().length - 1)];
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        GaleballMatch game = Matches.byId(match).orElse(null);
        if (game == null || pilot == null) {
            leave();
        } else if (getVehicle() instanceof BroomEntity broom) {
            broom.steer(pilot.fly(game, broom));
            if (game.phase() != MatchPhase.COUNTDOWN) {
                keepApart(game, broom);
            }
        } else {
            game.mount(this);
        }
    }

    /** Gives way to everybody who comes too close. */
    private void keepApart(GaleballMatch game, BroomEntity broom) {
        Vec3d here = getBoundingBox().getCenter();
        Vec3d push = Vec3d.ZERO;
        for (LivingEntity other : game.everybody()) {
            Vec3d away = here.subtract(other.getBoundingBox().getCenter());
            double distance = away.length();
            if (other != this && distance > 1.0E-3 && distance < ELBOW_ROOM) {
                push = push.add(away.multiply((ELBOW_ROOM - distance) / distance * GIVES_WAY));
            }
        }
        broom.setVelocity(broom.getVelocity().add(push));
    }

    /** Turns the head to something. */
    public void watch(Vec3d point) {
        getLookControl().lookAt(point.x, point.y, point.z, 16.0F, 90.0F);
    }

    /** Goes away in a puff of mist, and the broom with them. */
    public void leave() {
        if (getWorld() instanceof ServerWorld world && !isRemoved()) {
            Vec3d at = getBoundingBox().getCenter();
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, at).colors(house().baseColor(), house().lightColor()).intensity(1.1F).ticks(12).build());
            if (getVehicle() instanceof BroomEntity broom) {
                broom.discard();
            }
            discard();
        }
    }

    /** They do not get hurt. A good hit makes their broom swerve. */
    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.damage(source, amount);
        }
        if (!getWorld().isClient && source.getAttacker() != null && hurtTime == 0) {
            hurtTime = 10;
            maxHurtTime = 10;
            getWorld().sendEntityDamage(this, source);
            playHurtSound(source);
            if (getVehicle() instanceof BroomEntity broom) {
                broom.knock(getPos().subtract(source.getAttacker().getPos()).normalize().multiply(Math.min(0.5, 0.1 + amount * 0.03)));
            }
        }
        return true;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PLAYER_DEATH;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    protected boolean canStartRiding(Entity entity) {
        return entity instanceof BroomEntity;
    }
}
