package com.wizardingcraft.spell.clash;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.advancement.Deed;
import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.HeldSpells;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastService;
import com.wizardingcraft.spell.SpellDuelist;
import com.wizardingcraft.spell.SpellFocus;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Two spells that met head on and will not give way. The knot between them moves with every push, and when
 * time is up it breaks over whoever it is closer to.
 */
public final class SpellClash {
    public static final int DURATION = 50;
    /** Ticks in which the knot slides from where the bolts met to the middle, so that being quicker is no advantage. */
    private static final int SETTLE_TICKS = 8;
    /** How far one push moves the knot, as a share of the way between the two. */
    private static final float PUSH = 0.03F;
    private static final float MOST_LEAD = 0.42F;
    /** A lead smaller than this is no lead. */
    private static final float DRAW = 0.01F;
    private static final double FARTHEST = 48.0;

    /** Clicks are swallowed for a moment longer, or the last push would cast another spell. */
    private static final int REST_TICKS = 12;

    private static final int SHOW_INTERVAL = 2;
    private static final int SHAKE_INTERVAL = 4;
    private static final int CHIME_INTERVAL = 5;
    private static final float LOWEST_CHIME = 0.55F;
    private static final float HIGHEST_CHIME = 1.95F;

    private static final double THROW = 1.55;
    private static final double THROW_LIFT = 0.55;
    private static final float BLAST_SIZE = 4.2F;
    private static final double BLAST_AHEAD = 1.8;

    private static final Identifier GRIP = WizardingCraft.id("spell_clash");
    /** Both are rooted to the spot, more or less. */
    private static final Map<RegistryEntry<EntityAttribute>, Double> SLOWED = Map.of(
            EntityAttributes.GENERIC_MOVEMENT_SPEED, -0.6, EntityAttributes.GENERIC_JUMP_STRENGTH, -1.0);

    private static final SoundMix LOCK = SoundMix.of(SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 1.6F, 1.3F)
            .and(SoundEvents.BLOCK_ANVIL_LAND, 0.5F, 1.6F)
            .and(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.4F, 0.8F)
            .and(SoundEvents.BLOCK_BEACON_ACTIVATE, 1.2F, 1.6F);
    private static final SoundMix CHIME = SoundMix.of(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.1F, 1.0F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.6F, 1.0F)
            .and(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.5F, 1.0F)
            .and(SoundEvents.ENTITY_GUARDIAN_ATTACK, 0.35F, 1.0F);
    private static final SoundMix BREAK = SoundMix.of(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 3.0F, 0.7F)
            .and(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.4F, 1.2F)
            .and(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 1.2F, 0.9F)
            .and(SoundEvents.BLOCK_BELL_RESONATE, 1.6F, 0.7F);

    private final ServerWorld world;
    private final Side home;
    private final Side away;
    /** Where the bolts met, from 0 at the first wand to 1 at the other. */
    private final float meeting;
    /** How far the first side has pushed the knot towards the other. */
    private float lead;
    private int ticks;
    private int restLeft = REST_TICKS;
    private boolean isOver;

    SpellClash(ServerWorld world, SpellBoltEntity homeBolt, LivingEntity first, SpellBoltEntity awayBolt, LivingEntity second, Vec3d meeting) {
        this.world = world;
        this.home = new Side(first, homeBolt);
        this.away = new Side(second, awayBolt);
        Vec3d from = home.wand().pos();
        Vec3d way = away.wand().pos().subtract(from);
        this.meeting = (float) MathHelper.clamp(meeting.subtract(from).dotProduct(way) / Math.max(1.0E-3, way.lengthSquared()), 0.1, 0.9);
        home.brace();
        away.brace();
        LOCK.playAt(world, meeting);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, meeting)
                .colors(homeBolt.spell().primaryColor(), awayBolt.spell().primaryColor()).intensity(1.6F).ticks(14).build());
        show(SHOW_INTERVAL * 3);
    }

    ServerWorld world() {
        return world;
    }

    boolean involves(Entity entity) {
        return home.duelist == entity || away.duelist == entity;
    }

    void push(Entity duelist) {
        (home.duelist == duelist ? home : away).isPushing = true;
    }

    /** Whether it has been decided. The two take a breath after that. */
    boolean isOver() {
        return isOver;
    }

    /** @return false once the two are ready for another one */
    boolean tick() {
        if (isOver) {
            return --restLeft > 0;
        }
        ticks++;
        boolean homeStands = home.isStanding(world);
        boolean awayStands = away.isStanding(world);
        boolean isTooFar = home.duelist.squaredDistanceTo(away.duelist) > FARTHEST * FARTHEST;
        if (homeStands && awayStands && !isTooFar && ticks < DURATION) {
            lead = MathHelper.clamp(lead + (home.takePushes() - away.takePushes()) * PUSH, -MOST_LEAD, MOST_LEAD);
            crackle();
            return true;
        }
        isOver = true;
        home.release();
        away.release();
        show(1);
        if (!homeStands || !awayStands) {
            // Whoever breaks off has lost.
            overwhelm(homeStands ? home : awayStands ? away : null);
        } else {
            overwhelm(isTooFar || Math.abs(lead) < DRAW ? null : lead > 0.0F ? home : away);
        }
        return true;
    }

    private float balance() {
        float settled = MathHelper.clamp((float) ticks / SETTLE_TICKS, 0.0F, 1.0F);
        return MathHelper.lerp(settled * settled * (3.0F - 2.0F * settled), meeting, 0.5F) + lead;
    }

    private Vec3d knot() {
        return home.wand().pos().lerp(away.wand().pos(), balance());
    }

    private void crackle() {
        float progress = (float) ticks / DURATION;
        if (ticks % SHOW_INTERVAL == 0) {
            show(SHOW_INTERVAL * 3);
        }
        if (ticks % SHAKE_INTERVAL == 0) {
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHAKE, knot())
                    .intensity(0.1F + 0.3F * progress).ticks(SHAKE_INTERVAL * 2).build());
        }
        if (ticks % CHIME_INTERVAL == 0) {
            CHIME.playAt(world, knot(), MathHelper.lerp(progress, LOWEST_CHIME, HIGHEST_CHIME));
        }
    }

    private void show(int visibleTicks) {
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.CLASH, home.wand()).target(away.wand())
                .colors(home.bolt.spell().primaryColor(), away.bolt.spell().primaryColor())
                .effectId(SpellVfx.lastingId(home.duelist, VfxType.CLASH)).balance(balance())
                .intensity(0.85F * Math.max(home.bolt.brilliance(), away.bolt.brilliance()) + 0.35F * ticks / DURATION).ticks(visibleTicks).build());
    }

    /** @param winner null if nobody gave way. Then it breaks over both */
    private void overwhelm(@Nullable Side winner) {
        if (winner == null) {
            blast(knot(), 0xFFFFFF, 0xFFE9A8);
            home.throwBack(away, 0.6);
            away.throwBack(home, 0.6);
            return;
        }
        Side loser = winner == home ? away : home;
        Deed.WON_CLASH.by(winner.duelist);
        Vec3d middle = loser.duelist.getBoundingBox().getCenter();
        Vec3d toWinner = winner.duelist.getBoundingBox().getCenter().subtract(middle);
        // In front of the loser instead of around them, so that they get to see it.
        blast(middle.add(toWinner.normalize().multiply(Math.min(BLAST_AHEAD, toWinner.length() * 0.4))),
                winner.bolt.spell().primaryColor(), winner.bolt.spell().secondaryColor());
        if (loser.duelist.isAlive() && loser.duelist.getWorld() == world) {
            winner.bolt.breakThrough(loser.duelist);
            loser.throwBack(winner, 1.0);
        }
    }

    private void blast(Vec3d at, int primary, int secondary) {
        BREAK.playAt(world, at);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.EXPLOSION, at)
                .colors(primary, secondary).intensity(BLAST_SIZE).ticks(40).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.FLASH, at)
                .colors(primary, secondary).intensity(0.8F).ticks(12).build());
    }

    /** One of the two. */
    private static final class Side {
        private static final float TICKS_PER_SECOND = 20.0F;

        private final LivingEntity duelist;
        private final SpellBoltEntity bolt;
        private final float ownPushesPerTick;
        /** At most one push a tick counts, however fast somebody can click. */
        private boolean isPushing;

        private Side(LivingEntity duelist, SpellBoltEntity bolt) {
            this.duelist = duelist;
            this.bolt = bolt;
            this.ownPushesPerTick = ownPushes(duelist) / TICKS_PER_SECOND;
        }

        private static float ownPushes(LivingEntity duelist) {
            if (duelist instanceof SpellDuelist other) {
                return other.clashPushes();
            }
            if (duelist instanceof ServerPlayerEntity player) {
                ItemStack stack = SpellCastService.heldFocus(player);
                return stack.getItem() instanceof SpellFocus focus ? focus.clashPushes(stack) : 0.0F;
            }
            return 0.0F;
        }

        private VfxPoint wand() {
            return VfxPoint.wandOf(duelist);
        }

        private float takePushes() {
            float pushes = ownPushesPerTick + (isPushing ? 1.0F : 0.0F);
            isPushing = false;
            return pushes;
        }

        private boolean isStanding(ServerWorld world) {
            return duelist.isAlive() && !duelist.isRemoved() && duelist.getWorld() == world
                    && (!(duelist instanceof ServerPlayerEntity player) || SpellCastService.isReady(player));
        }

        private void brace() {
            if (duelist instanceof ServerPlayerEntity player) {
                HeldSpells.interrupt(player);
            }
            SLOWED.forEach((attribute, change) -> {
                EntityAttributeInstance instance = duelist.getAttributeInstance(attribute);
                if (instance != null) {
                    instance.updateModifier(new EntityAttributeModifier(GRIP, change, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            });
        }

        private void release() {
            SLOWED.keySet().forEach(attribute -> {
                EntityAttributeInstance instance = duelist.getAttributeInstance(attribute);
                if (instance != null) {
                    instance.removeModifier(GRIP);
                }
            });
        }

        private void throwBack(Side other, double share) {
            Vec3d away = duelist.getPos().subtract(other.duelist.getPos()).multiply(1.0, 0.0, 1.0);
            away = away.lengthSquared() < 1.0E-4 ? Vec3d.ZERO : away.normalize();
            double give = share * (1.0 - duelist.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE));
            duelist.setVelocity(away.x * THROW * give, THROW_LIFT * give, away.z * THROW * give);
            duelist.velocityModified = true;
        }
    }
}
