package com.wizardingcraft.spell.effect;

import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.HeldSpell;
import com.wizardingcraft.spell.HeldSpells;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ShulkerBulletEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** Mirrorward: a pane of sea-glass that throws arrows, fireballs and spells back along its caster's aim. */
public final class MirrorwardSpell implements SpellEffect.Channel {
    /** Blocks between the caster's eyes and the pane. */
    public static final double DISTANCE = 2.0;
    public static final double HALF_WIDTH = 1.15;
    public static final double HALF_HEIGHT = 1.3;
    private static final int MAX_TICKS = 120;
    private static final double MIN_RETURN_SPEED = 1.0;

    private static final SoundMix RAISE = SoundMix.of(SoundEvents.BLOCK_AMETHYST_CLUSTER_PLACE, 1.0F, 0.7F)
            .and(SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.4F, 1.8F)
            .and(SoundEvents.BLOCK_GLASS_PLACE, 1.0F, 0.6F);
    private static final SoundMix CLANG = SoundMix.of(SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 1.2F, 1.4F)
            .and(SoundEvents.ITEM_TRIDENT_HIT_GROUND, 0.8F, 1.6F)
            .and(SoundEvents.BLOCK_GLASS_BREAK, 0.45F, 1.8F)
            .and(SoundEvents.BLOCK_BELL_USE, 0.5F, 2.0F);
    private static final SoundMix LOWER = SoundMix.of(SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, 0.7F, 0.8F)
            .and(SoundEvents.BLOCK_BEACON_DEACTIVATE, 0.3F, 1.9F);

    @Override
    public HeldSpell begin(SpellCastContext cast) {
        RAISE.playOn(cast.caster());
        return new Pane(cast, MAX_TICKS + cast.focus().extraHoldTicks(cast.focusStack(), cast.spell()));
    }

    /**
     * Whether somebody's raised pane stands between them and this point. If so it rings, as it would for
     * an arrow. For flames and jets, which are not things that can be sent back.
     */
    public static boolean turnsAside(Entity target, Vec3d from) {
        Pane pane = HeldSpells.find(target, Pane.class);
        if (pane == null) {
            return false;
        }
        Vec3d chest = target.getPos().add(0.0, target.getHeight() * 0.6, 0.0);
        Vec3d contact = pane.crossing(from, chest);
        if (contact == null) {
            return false;
        }
        ring((ServerWorld) target.getWorld(), contact, pane.normal);
        return true;
    }

    /** What is heard and seen where something meets a pane. */
    public static void ring(ServerWorld world, Vec3d at, Vec3d normal) {
        CLANG.playAt(world, at);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, at)
                .colors(0x8CF0DC, 0xE6FFFA).intensity(0.55F).ticks(12).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SPARKS, at).target(at.add(normal.multiply(2.0)))
                .colors(0xE6FFFA, 0x8CF0DC).intensity(14.0F).ticks(10).build());
    }

    /** Whether something is about to fly through an upright pane that somebody holds in front of them. */
    public static boolean meets(ProjectileEntity projectile, Vec3d middle, Vec3d normal) {
        Vec3d from = projectile.getPos().subtract(middle);
        Vec3d to = from.add(projectile.getVelocity());
        double before = from.dotProduct(normal);
        double after = to.dotProduct(normal);
        if (before <= 0.0 || after > 0.0) {
            return false;
        }
        Vec3d offset = from.lerp(to, before / (before - after));
        return offset.horizontalLengthSquared() <= HALF_WIDTH * HALF_WIDTH && Math.abs(offset.y) <= HALF_HEIGHT;
    }

    /** Turns something around where it meets a pane. From then on it belongs to whoever holds the pane. */
    public static void sendBack(LivingEntity holder, ProjectileEntity projectile, Vec3d contact, Vec3d normal) {
        ring((ServerWorld) holder.getWorld(), contact, normal);
        if (projectile instanceof ShulkerBulletEntity) {
            // It would only turn round and come back to whoever it was meant for.
            projectile.discard();
            return;
        }
        double speed = Math.max(MIN_RETURN_SPEED, projectile.getVelocity().length());
        projectile.deflect((turned, deflector, random) -> {
            turned.setPosition(contact.add(normal.multiply(0.15)));
            turned.setVelocity(normal.multiply(speed));
            turned.setYaw((float) (MathHelper.atan2(normal.x, normal.z) * MathHelper.DEGREES_PER_RADIAN));
            turned.setPitch((float) (MathHelper.atan2(normal.y, normal.horizontalLength()) * MathHelper.DEGREES_PER_RADIAN));
            turned.velocityDirty = true;
        }, holder, holder, true);
    }

    /** The pane itself, which tilts and turns with its caster. */
    static final class Pane implements HeldSpell {
        private static final int RENEW_TICKS = 10;
        private static final double SEARCH_RADIUS = 6.0;

        private final int maxTicks;
        private Vec3d middle;
        private Vec3d normal;
        private Vec3d right;
        private Vec3d up;

        private Pane(SpellCastContext cast, int maxTicks) {
            this.maxTicks = maxTicks;
            turn(cast);
        }

        private void turn(SpellCastContext cast) {
            normal = cast.aim();
            middle = cast.ahead(DISTANCE);
            float yaw = cast.caster().getYaw() * MathHelper.RADIANS_PER_DEGREE;
            right = new Vec3d(-MathHelper.cos(yaw), 0.0, -MathHelper.sin(yaw));
            up = right.crossProduct(normal).normalize();
        }

        /** Where a straight path from the far side to the near side goes through the pane, or null. */
        private @Nullable Vec3d crossing(Vec3d from, Vec3d to) {
            double before = from.subtract(middle).dotProduct(normal);
            double after = to.subtract(middle).dotProduct(normal);
            if (before <= 0.0 || after > 0.0) {
                return null;
            }
            Vec3d point = from.lerp(to, before / (before - after));
            Vec3d offset = point.subtract(middle);
            return Math.abs(offset.dotProduct(right)) <= HALF_WIDTH && Math.abs(offset.dotProduct(up)) <= HALF_HEIGHT ? point : null;
        }

        @Override
        public boolean tick(SpellCastContext cast, int heldTicks) {
            if (heldTicks > maxTicks) {
                return false;
            }
            turn(cast);
            Box area = new Box(middle, middle).expand(SEARCH_RADIUS);
            for (ProjectileEntity projectile : cast.world().getEntitiesByClass(ProjectileEntity.class, area, Entity::isAlive)) {
                Vec3d contact = crossing(projectile.getPos(), projectile.getPos().add(projectile.getVelocity()));
                if (contact != null && !(projectile instanceof FishingBobberEntity)) {
                    sendBack(cast.caster(), projectile, contact, normal);
                }
            }
            if (heldTicks % RENEW_TICKS == 1) {
                show(cast, RENEW_TICKS + 6);
            }
            return true;
        }

        private static void show(SpellCastContext cast, int ticks) {
            SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.PANE, VfxPoint.on(cast.caster(), cast.caster().getStandingEyeHeight()))
                    .target(cast.ahead(DISTANCE)).colorsOf(cast.spell()).effectId(SpellVfx.lastingId(cast.caster(), VfxType.PANE))
                    .intensity(cast.brilliance()).ticks(ticks).build());
        }

        @Override
        public void end(SpellCastContext cast, int heldTicks) {
            LOWER.playOn(cast.caster());
            show(cast, 4);
        }
    }
}
