package com.wizardingcraft.effect;

import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.network.payload.FloatingTextPayload;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

/** Fairwind Cordial: a golden glow, spells that always find the weak spot, and arrows that somehow miss. */
public class FairwindEffect extends StatusEffect {
    public static final float CRITICAL = 1.5F;
    public static final float SLIP_CHANCE = 0.35F;
    private static final int GLOW_TICKS = 30;
    /** Spells that hurt a little at a time do not flash at every bit of it. */
    private static final float WORTH_SHOWING = 3.0F;
    private static final double SIDESTEP = 0.42;
    private static final SoundMix SLIP = SoundMix.of(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.7F, 1.6F).and(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 0.8F, 1.7F);
    private static final SoundMix STRIKE = SoundMix.of(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 0.9F).and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 1.6F);

    public FairwindEffect() {
        super(StatusEffectCategory.BENEFICIAL, Brew.FAIRWIND_CORDIAL.color());
    }

    public static void registerLuck() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !slipsAway(entity, source));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, dealt, taken, blocked) -> {
            if (!blocked && taken >= WORTH_SHOWING && isCritical(source)) {
                strike(entity);
            }
        });
    }

    /** What a spell does to its victim, once luck has had its say. */
    public static float strengthen(DamageSource source, float amount) {
        return isCritical(source) ? amount * CRITICAL : amount;
    }

    private static boolean isCritical(DamageSource source) {
        return ModDamageTypes.isSpell(source) && source.getAttacker() instanceof LivingEntity caster && caster.hasStatusEffect(ModStatusEffects.FAIRWIND);
    }

    private static void strike(LivingEntity victim) {
        if (victim.getWorld() instanceof ServerWorld world) {
            STRIKE.playOn(victim);
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, VfxPoint.on(victim, victim.getHeight() * 0.6))
                    .colors(Brew.FAIRWIND_CORDIAL.shine(), Brew.FAIRWIND_CORDIAL.color()).intensity(1.1F).ticks(12).build());
            SpellVfx.broadcast(world, new FloatingTextPayload(victim.getPos().add(0.0, victim.getHeight() + 0.5, 0.0),
                    Text.translatable("message.wizardingcraft.critical"), Text.empty(), Brew.FAIRWIND_CORDIAL.color(), 0.8F, 26));
        }
    }

    private static boolean slipsAway(LivingEntity entity, DamageSource source) {
        if (!entity.hasStatusEffect(ModStatusEffects.FAIRWIND) || !(source.isIn(DamageTypeTags.IS_PROJECTILE) || ModDamageTypes.isSpell(source))
                || entity.getRandom().nextFloat() >= SLIP_CHANCE) {
            return false;
        }
        if (entity.getWorld() instanceof ServerWorld world) {
            Vec3d from = source.getPosition() == null ? entity.getRotationVector() : source.getPosition().subtract(entity.getPos());
            Vec3d side = new Vec3d(-from.z, 0.0, from.x).normalize().multiply(entity.getRandom().nextBoolean() ? SIDESTEP : -SIDESTEP);
            SLIP.playOn(entity);
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SILHOUETTE, entity.getPos()).target(entity.getPos().add(entity.getRotationVector(0.0F, entity.getYaw())))
                    .colors(Brew.FAIRWIND_CORDIAL.shine(), Brew.FAIRWIND_CORDIAL.color()).ticks(14).build());
            SpellVfx.broadcast(world, new FloatingTextPayload(entity.getPos().add(0.0, entity.getHeight() + 0.4, 0.0),
                    Text.translatable("message.wizardingcraft.slipped"), Text.empty(), Brew.FAIRWIND_CORDIAL.shine(), 0.75F, 22));
            entity.addVelocity(side.x, 0.08, side.z);
            entity.velocityModified = true;
        }
        return true;
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        if (entity.getWorld() instanceof ServerWorld world && entity.age % (GLOW_TICKS / 2) == 0 && !entity.isInvisible()) {
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.AURA, VfxPoint.on(entity, 0.0)).effectId(SpellVfx.lastingId(entity, VfxType.AURA))
                    .colors(Brew.FAIRWIND_CORDIAL.color(), Brew.FAIRWIND_CORDIAL.shine()).intensity(entity.getHeight()).ticks(GLOW_TICKS).build());
        }
        return true;
    }
}
