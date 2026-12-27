package com.wizardingcraft.entity;

import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.FloatingTextPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.BoltImpact;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellDuelist;
import com.wizardingcraft.spell.SpellEffects;
import com.wizardingcraft.spell.SpellFocus;
import com.wizardingcraft.spell.SpellTarget;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import net.minecraft.block.Blocks;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.Locale;

/**
 * An old ship's figurehead that pupils practise on. It takes every spell and blow without breaking, says what
 * each one did, and can be told to shoot back without hurting anybody.
 */
public class OldFigureheadEntity extends LivingEntity implements SpellTarget, SpellDuelist {
    /** What it does about the spells it is shot at with. */
    public enum Mode {
        /** Nothing at all. */
        STILL,
        /** Sends the same bolt back a moment after it was hit. */
        ANSWERS,
        /** Shoots at once, so that the two bolts meet and clash. */
        DUELS;

        private Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        private static Mode byIndex(int index) {
            return values()[MathHelper.clamp(index, 0, values().length - 1)];
        }
    }

    /** The colour of its lantern before anybody has cast at it. */
    private static final int LAMPLIGHT = 0xFFC46B;
    private static final int GOLD = 0xFFD23F;
    private static final int PLAIN = 0xFFFFFF;

    private static final TrackedData<Byte> MODE = DataTracker.registerData(OldFigureheadEntity.class, TrackedDataHandlerRegistry.BYTE);
    private static final TrackedData<Integer> LANTERN = DataTracker.registerData(OldFigureheadEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Vector3f> SHOVE = DataTracker.registerData(OldFigureheadEntity.class, TrackedDataHandlerRegistry.VECTOR3F);

    /** The lantern in its chest: blocks above its feet, and in front of its middle. */
    private static final double LANTERN_HEIGHT = 1.36;
    private static final double LANTERN_AHEAD = 0.42;

    private static final int ANSWER_TICKS = 12;
    private static final double ANSWER_SPEED = 1.7;
    private static final int DUEL_REST_TICKS = 30;
    private static final double DUEL_SPEED = 2.1;
    /** What it duels with: the first of these that is not what it was shot at with. */
    private static final List<SpellDefinition> DUEL_SPELLS = List.of(SpellCatalog.STONESTILL, SpellCatalog.UNHAND);
    /** As a steady but not very quick finger. */
    private static final float CLASH_PUSHES = 4.0F;
    private static final float TURN_SPEED = 9.0F;

    /** Hits this close together are added up. */
    private static final int COMBO_TICKS = 30;
    private static final int POPUP_TICKS = 34;
    /** Blocks above its head. */
    private static final double POPUP_HEIGHT = 0.3;
    private static final int BLOOD = 0xF0506A;

    /** How it sways on the client: a stiff spring, in radians. */
    private static final float SWAY_PER_SHOVE = 0.16F;
    private static final float MOST_SWAY_SPEED = 0.24F;
    private static final float STIFFNESS = 0.19F;
    private static final float DAMPING = 0.13F;

    private static final SoundMix KNOCK = SoundMix.of(SoundEvents.ENTITY_ARMOR_STAND_HIT, 0.9F, 0.8F)
            .and(SoundEvents.BLOCK_WOOD_HIT, 1.0F, 0.6F);
    private static final SoundMix TAKE_DOWN = SoundMix.of(SoundEvents.ENTITY_ARMOR_STAND_BREAK, 1.0F, 0.8F)
            .and(SoundEvents.BLOCK_WOOD_BREAK, 1.0F, 0.7F);
    private static final SoundMix ANSWER = SoundMix.of(SoundEvents.ENTITY_BREEZE_SHOOT, 0.7F, 1.1F)
            .and(SoundEvents.BLOCK_LANTERN_HIT, 1.0F, 0.8F);
    private static final SoundMix SWITCH = SoundMix.of(SoundEvents.BLOCK_LANTERN_PLACE, 1.0F, 1.0F)
            .and(SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_ON, 0.6F, 1.0F);

    /** Everything it took in this tick, shown as one number. */
    private float hurt;
    /** The same for its bleeding, which is not the doing of whatever else hits it at the time. */
    private float bled;
    private @Nullable SpellDefinition spell;
    private boolean wasTouched;

    private float comboHurt;
    private int comboHits;
    private int lastHitAge;

    private float wantedYaw;
    private int answersAt = -1;
    private int duelsFrom;

    private float swayX;
    private float swayZ;
    private float previousSwayX;
    private float previousSwayZ;
    private float swaySpeedX;
    private float swaySpeedZ;

    public OldFigureheadEntity(EntityType<? extends OldFigureheadEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return createLivingAttributes();
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MODE, (byte) Mode.ANSWERS.ordinal());
        builder.add(LANTERN, LAMPLIGHT);
        builder.add(SHOVE, new Vector3f());
    }

    public Mode mode() {
        return Mode.byIndex(dataTracker.get(MODE));
    }

    public void setMode(Mode mode) {
        dataTracker.set(MODE, (byte) mode.ordinal());
    }

    /** The colour of the last spell that reached it. */
    public int lanternColor() {
        return dataTracker.get(LANTERN);
    }

    /** Which way it faces from now on. */
    public void face(float yaw) {
        wantedYaw = yaw;
        setYaw(yaw);
        setBodyYaw(yaw);
        setHeadYaw(yaw);
        prevYaw = yaw;
        prevBodyYaw = yaw;
        prevHeadYaw = yaw;
    }

    // Spells.

    @Override
    public void struckBy(SpellDefinition spell, @Nullable Entity caster) {
        if (getWorld().isClient) {
            return;
        }
        this.spell = spell;
        wasTouched = true;
        dataTracker.set(LANTERN, spell.primaryColor());
        if (!(caster instanceof LivingEntity shooter) || caster == this) {
            return;
        }
        turnTo(caster.getPos());
        if (mode() == Mode.ANSWERS && answersAt < 0 && SpellEffects.of(spell) instanceof BoltImpact) {
            answersAt = age + ANSWER_TICKS;
            SpellTimers.after((ServerWorld) getWorld(), ANSWER_TICKS, () -> {
                answersAt = -1;
                if (isAlive() && shooter.isAlive() && shooter.getWorld() == getWorld()) {
                    shoot(spell, shooter.getBoundingBox().getCenter(), ANSWER_SPEED);
                }
            });
        }
    }

    @Override
    public void faceBolt(SpellBoltEntity bolt) {
        if (mode() != Mode.DUELS || bolt.isPractice() || age < duelsFrom) {
            return;
        }
        duelsFrom = age + DUEL_REST_TICKS;
        if (bolt.getOwner() != null) {
            face((float) Math.toDegrees(Math.atan2(getX() - bolt.getX(), bolt.getZ() - getZ())));
        }
        SpellDefinition answer = DUEL_SPELLS.stream().filter(spell -> spell != bolt.spell()).findFirst().orElse(SpellCatalog.UNHAND);
        dataTracker.set(LANTERN, answer.primaryColor());
        shoot(answer, bolt.getPos(), DUEL_SPEED);
    }

    private void shoot(SpellDefinition answer, Vec3d at, double speed) {
        Vec3d from = spellSource(1.0F);
        ANSWER.playAt(getWorld(), from);
        SpellBoltEntity.shootForPractice(this, answer, from, at.subtract(from).normalize().multiply(speed));
    }

    @Override
    public Vec3d spellSource(float tickDelta) {
        double scale = getScale();
        return getLerpedPos(tickDelta).add(Vec3d.fromPolar(0.0F, getYaw(tickDelta)).multiply(LANTERN_AHEAD * scale)).add(0.0, LANTERN_HEIGHT * scale, 0.0);
    }

    @Override
    public float clashPushes() {
        return CLASH_PUSHES;
    }

    // Blows.

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (getWorld().isClient || isRemoved()) {
            return false;
        }
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            takeDown(false);
            return false;
        }
        if (source.getSource() instanceof PlayerEntity player && player.isSneaking() && player.canModifyBlocks()) {
            takeDown(!player.isCreative());
            return false;
        }
        if (!isWorthNoting(source)) {
            return false;
        }
        wasTouched = true;
        if (source.isOf(ModDamageTypes.BLEED)) {
            bled += amount;
        } else {
            hurt += amount;
        }
        return true;
    }

    /** Weather, water and tight corners do not count. */
    private static boolean isWorthNoting(DamageSource source) {
        return source.getAttacker() != null || source.isIn(DamageTypeTags.IS_FIRE) || source.isIn(DamageTypeTags.IS_EXPLOSION)
                || source.isOf(ModDamageTypes.BLEED) || source.isOf(DamageTypes.MAGIC) || source.isOf(DamageTypes.WITHER);
    }

    /** Healing it does nothing, but it is glad to say how much it was. */
    @Override
    public void heal(float amount) {
        if (getWorld() instanceof ServerWorld world) {
            popUp(world, Text.literal("+" + number(amount)), null, SpellCatalog.MENDLIGHT.primaryColor(), 1.2F);
        }
    }

    private void takeDown(boolean dropItem) {
        ServerWorld world = (ServerWorld) getWorld();
        TAKE_DOWN.playOn(this);
        world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.DARK_OAK_PLANKS.getDefaultState()),
                getX(), getBodyY(0.55), getZ(), 24, getWidth() * 0.3, getHeight() * 0.3, getWidth() * 0.3, 0.05);
        if (dropItem) {
            dropStack(new ItemStack(ModItems.OLD_FIGUREHEAD));
        }
        discard();
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || player.isSpectator()
                || player.getMainHandStack().getItem() instanceof SpellFocus || player.getOffHandStack().getItem() instanceof SpellFocus) {
            return ActionResult.PASS;
        }
        if (!getWorld().isClient) {
            setMode(mode().next());
            SWITCH.playAt(getWorld(), spellSource(1.0F), 0.8F + 0.25F * mode().ordinal());
            player.sendMessage(Text.translatable("message.wizardingcraft.figurehead." + mode().key()), true);
        }
        return ActionResult.success(getWorld().isClient);
    }

    // What it says about them.

    private void report(ServerWorld world) {
        if (wasTouched) {
            KNOCK.playOn(this);
            if (bled > 0.0F) {
                popUpHurt(world, bled, ModStatusEffects.BLEEDING.value().getName().copy().withColor(BLOOD));
            }
            Text name = spell == null ? null : spell.displayName().copy().withColor(spell.primaryColor());
            if (hurt > 0.0F) {
                popUpHurt(world, hurt, name);
            } else if (name != null) {
                popUp(world, name, null, PLAIN, 1.0F);
            }
            lastHitAge = age;
            hurt = 0.0F;
            bled = 0.0F;
            spell = null;
            wasTouched = false;
        } else if (comboHits > 0 && age - lastHitAge > COMBO_TICKS && !isOnFire()) {
            if (comboHits > 1) {
                popUp(world, Text.translatable("message.wizardingcraft.figurehead.total", number(comboHurt)), null, GOLD, 1.5F);
            }
            comboHurt = 0.0F;
            comboHits = 0;
        }
    }

    private void popUpHurt(ServerWorld world, float amount, @Nullable Text cause) {
        popUp(world, Text.literal(number(amount)), cause, amount >= 100.0F ? GOLD : PLAIN, 1.3F + 0.35F * (float) Math.log10(1.0F + amount));
        comboHurt += amount;
        comboHits++;
    }

    private void popUp(ServerWorld world, Text text, @Nullable Text caption, int color, float size) {
        SpellVfx.broadcast(world, new FloatingTextPayload(getPos().add(0.0, getHeight() + POPUP_HEIGHT, 0.0), text,
                caption == null ? Text.empty() : caption, color, size, POPUP_TICKS));
    }

    /** With one decimal, but only if it has any. */
    private static String number(float amount) {
        float tenths = Math.round(amount * 10.0F) / 10.0F;
        return tenths == Math.round(tenths) ? Integer.toString(Math.round(tenths)) : Float.toString(tenths);
    }

    // Movement.

    @Override
    public void tick() {
        if (getWorld() instanceof ServerWorld world) {
            Vec3d velocity = getVelocity();
            // Its feet stay where they are. Whatever pushed it only makes it sway.
            if (velocity.horizontalLengthSquared() > 1.0E-4) {
                // The game does not send the same value twice, so each one is a little different.
                dataTracker.set(SHOVE, new Vector3f((float) velocity.x, age * 1.0E-4F, (float) velocity.z));
            }
            setVelocity(0.0, Math.min(0.0, velocity.y), 0.0);
            report(world);
            setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), wantedYaw, TURN_SPEED));
        } else {
            sway();
        }
        super.tick();
        setBodyYaw(getYaw());
        setHeadYaw(getYaw());
    }

    private void turnTo(Vec3d target) {
        wantedYaw = (float) Math.toDegrees(Math.atan2(getX() - target.x, target.z - getZ()));
    }

    @Override
    public void onTrackedDataSet(TrackedData<?> data) {
        super.onTrackedDataSet(data);
        if (SHOVE.equals(data) && getWorld().isClient && age > 0) {
            Vector3f shove = dataTracker.get(SHOVE);
            swaySpeedX = MathHelper.clamp(swaySpeedX + shove.x * SWAY_PER_SHOVE, -MOST_SWAY_SPEED, MOST_SWAY_SPEED);
            swaySpeedZ = MathHelper.clamp(swaySpeedZ + shove.z * SWAY_PER_SHOVE, -MOST_SWAY_SPEED, MOST_SWAY_SPEED);
        }
    }

    private void sway() {
        previousSwayX = swayX;
        previousSwayZ = swayZ;
        swaySpeedX -= swayX * STIFFNESS + swaySpeedX * DAMPING;
        swaySpeedZ -= swayZ * STIFFNESS + swaySpeedZ * DAMPING;
        swayX += swaySpeedX;
        swayZ += swaySpeedZ;
    }

    /** How far it leans towards +x, in radians. */
    public float swayX(float tickDelta) {
        return MathHelper.lerp(tickDelta, previousSwayX, swayX);
    }

    /** How far it leans towards +z, in radians. */
    public float swayZ(float tickDelta) {
        return MathHelper.lerp(tickDelta, previousSwayZ, swayZ);
    }

    @Override
    public boolean isCollidable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluids() {
        return false;
    }

    /** Keeps monsters from hunting it. */
    @Override
    public boolean isMobOrPlayer() {
        return false;
    }

    @Override
    public PistonBehavior getPistonBehavior() {
        return PistonBehavior.IGNORE;
    }

    // Belongings.

    @Override
    public Iterable<ItemStack> getArmorItems() {
        return List.of();
    }

    @Override
    public ItemStack getEquippedStack(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void equipStack(EquipmentSlot slot, ItemStack stack) {
        // Nothing fits on it, so whatever it is given falls to the ground.
        if (!stack.isEmpty() && !getWorld().isClient) {
            dropStack(stack);
        }
    }

    @Override
    public Arm getMainArm() {
        return Arm.RIGHT;
    }

    @Override
    public ItemStack getPickBlockStack() {
        return new ItemStack(ModItems.OLD_FIGUREHEAD);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putString("mode", mode().key());
        nbt.putInt("lantern", lanternColor());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        for (Mode mode : Mode.values()) {
            if (mode.key().equals(nbt.getString("mode"))) {
                setMode(mode);
            }
        }
        if (nbt.contains("lantern")) {
            dataTracker.set(LANTERN, nbt.getInt("lantern"));
        }
        wantedYaw = getYaw();
    }
}
