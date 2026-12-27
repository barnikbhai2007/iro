package com.wizardingcraft.spell.effect;

import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTarget;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

/** Squall: a wall of wind that throws creatures, missiles and loose things away. Cast at the ground, it throws the caster up instead. */
public final class SquallSpell implements SpellEffect.Tap {
    private static final double REACH = 10.0;
    private static final double HALF_ANGLE = Math.toRadians(33.0);
    /** How fast the front of the wind travels, in blocks per tick. */
    private static final double SPREAD = 1.8;
    private static final double SHOVE = 1.9;
    /** What is left of the shove at the far end. */
    private static final double FAR_SHARE = 0.55;
    private static final double LIFT = 0.42;
    private static final double MISSILE_SPEED = 1.4;
    /** Too great a creature only sways. */
    private static final double UNYIELDING_SHARE = 0.25;
    /** How far down one has to aim to ride the wind up. */
    private static final double RIDE_AIM = -0.7;
    private static final double RIDE = 1.05;

    private static final SoundMix HOWL = SoundMix.of(SoundEvents.ENTITY_BREEZE_WIND_BURST.value(), 1.3F, 0.7F)
            .and(SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), 1.2F, 0.6F)
            .and(SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 0.9F, 0.6F)
            .and(SoundEvents.ENTITY_PHANTOM_FLAP, 1.0F, 0.5F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        ServerPlayerEntity caster = cast.caster();
        Vec3d tip = cast.from();
        for (Entity thing : SpellTargeting.findInCone(caster, Entity.class, tip, cast.aim(), REACH, HALF_ANGLE,
                found -> !SpellTargeting.isFriend(caster, found))) {
            double distance = thing.getPos().distanceTo(tip);
            SpellTimers.after(cast.world(), (int) (distance / SPREAD), () -> blow(cast, thing, 1.0 - (1.0 - FAR_SHARE) * Math.min(1.0, distance / REACH)));
        }
        if (cast.aim().y < RIDE_AIM) {
            Vec3d up = cast.aim().multiply(-RIDE * cast.power());
            caster.setVelocity(caster.getVelocity().multiply(1.0, 0.0, 1.0).add(up));
            caster.velocityModified = true;
            caster.onLanding();
        }
        HOWL.playOn(caster);
        SpellVfx.broadcast(cast.world(), SpellVfxPayload.builder(VfxType.GUST, VfxPoint.wandOf(caster))
                .target(cast.ahead(REACH)).colorsOf(cast.spell()).intensity((float) REACH).ticks(18).build());
        return SpellCastResult.SUCCESS;
    }

    private static void blow(SpellCastContext cast, Entity thing, double share) {
        if (thing.isRemoved() || thing.getWorld() != cast.world()) {
            return;
        }
        Vec3d away = thing.getBoundingBox().getCenter().subtract(cast.from()).normalize().add(cast.aim()).normalize();
        double strength = SHOVE * share * cast.power();
        if (thing instanceof ProjectileEntity missile) {
            turn(cast, missile, away);
        } else if (!(thing instanceof LivingEntity living)) {
            thing.setVelocity(away.multiply(strength * 0.6).add(0.0, LIFT * 0.7, 0.0));
            thing.velocityModified = true;
        } else if (SpellTargeting.canHarm(cast.caster(), living)) {
            SpellTarget.tell(living, cast.spell(), cast.caster());
            double give = (1.0 - living.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE))
                    * (SpellTargeting.isUnyielding(living) ? UNYIELDING_SHARE : 1.0);
            living.setVelocity(living.getVelocity().multiply(0.4).add(away.x * strength * give, (LIFT + Math.max(0.0, away.y) * 0.5) * give, away.z * strength * give));
            living.velocityModified = true;
            living.setAttacker(cast.caster());
        }
    }

    private static void turn(SpellCastContext cast, ProjectileEntity missile, Vec3d away) {
        double speed = missile.getVelocity().length();
        // An arrow that already sticks in something stays there.
        if (speed < 0.1 || missile.getOwner() == cast.caster()) {
            return;
        }
        missile.deflect((projectile, deflector, random) -> {
            projectile.setVelocity(away.multiply(Math.max(speed, MISSILE_SPEED)));
            projectile.velocityDirty = true;
        }, cast.caster(), cast.caster(), true);
    }
}
