package com.wizardingcraft.spell.effect;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.config.WizardingConfig;
import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.spell.BoltFlight;
import com.wizardingcraft.spell.BoltImpact;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTarget;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import com.wizardingcraft.world.SkerryRealm;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import net.minecraft.world.explosion.ExplosionBehavior;
import org.jetbrains.annotations.Nullable;

/**
 * Shoreshatter: a white-hot orb, lobbed, that bursts like a wave against a cliff. The caster is thrown like
 * everyone else but not hurt, which makes it a way to jump very high.
 */
public final class ShoreshatterSpell implements SpellEffect.Tap, BoltImpact {
    private static final double SPEED = 1.5;
    private static final BoltFlight LOB = new BoltFlight(0.045, 60, 0.45F);
    /** Aimed a little high, so that it comes down about where the caster is looking. */
    private static final double RAISE = 0.15;
    private static final double RADIUS = 4.5;
    private static final float DAMAGE = 14.0F;
    /** What is left of the damage at the very edge. */
    private static final double EDGE_SHARE = 0.4;
    private static final double THROW = 1.35;
    /** In the game's own measure, in which a creeper is 3. */
    private static final float QUARRY_POWER = 2.7F;
    /** Our own blast is louder and brighter than the game's, so that one has to keep quiet. */
    private static final ParticleEffect NO_PARTICLE = new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.AIR.getDefaultState());

    private static final SoundMix LAUNCH = SoundMix.of(SoundEvents.ENTITY_BLAZE_SHOOT, 0.8F, 0.6F)
            .and(SoundEvents.ENTITY_GHAST_SHOOT, 0.5F, 0.7F)
            .and(SoundEvents.ITEM_TRIDENT_THROW.value(), 1.0F, 0.6F);
    private static final SoundMix BOOM = SoundMix.of(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 3.0F, 0.75F)
            .and(SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 1.6F, 0.7F)
            .and(SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1.8F, 0.6F)
            .and(SoundEvents.BLOCK_DEEPSLATE_BREAK, 1.6F, 0.6F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        SpellBoltEntity.shoot(cast, cast.aim().add(0.0, RAISE, 0.0).normalize(), SPEED, 0.0F);
        LAUNCH.playOn(cast.caster());
        return SpellCastResult.SUCCESS;
    }

    @Override
    public BoltFlight flight() {
        return LOB;
    }

    @Override
    public void strike(SpellBoltEntity bolt, Entity target) {
        shatter(bolt, target.getBoundingBox().getCenter());
    }

    @Override
    public void splash(SpellBoltEntity bolt, BlockHitResult hit) {
        shatter(bolt, BoltImpact.beside(hit, 0.35));
    }

    private static void shatter(SpellBoltEntity bolt, Vec3d at) {
        ServerWorld world = (ServerWorld) bolt.getWorld();
        BOOM.playAt(world, at);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.EXPLOSION, at)
                .colorsOf(bolt.spell()).intensity((float) RADIUS * 0.78F * bolt.brilliance()).ticks(40).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.FLASH, at)
                .colorsOf(bolt.spell()).intensity(0.4F).ticks(8).build());
        for (LivingEntity near : world.getEntitiesByClass(LivingEntity.class, new Box(at, at).expand(RADIUS + 1.0),
                creature -> creature.isAlive() && !creature.isSpectator())) {
            blast(bolt, at, near);
        }
        quarry(bolt, world, at);
    }

    private static void blast(SpellBoltEntity bolt, Vec3d at, LivingEntity near) {
        Entity caster = bolt.getOwner();
        double distance = Math.max(0.0, near.getBoundingBox().getCenter().distanceTo(at) - near.getWidth() * 0.5);
        boolean isCaster = near == caster;
        if (distance > RADIUS || !isCaster && !SpellTargeting.canHarm(caster, near) || !SpellTargeting.isExposed(bolt, at, near)) {
            return;
        }
        // At full strength up to half way.
        double share = Math.clamp(2.0 - 2.0 * distance / RADIUS, EDGE_SHARE, 1.0);
        if (!isCaster) {
            SpellTarget.tell(near, bolt.spell(), caster);
            near.damage(ModDamageTypes.source(ModDamageTypes.BLAST, bolt, caster), (float) (DAMAGE * share) * bolt.power());
        }
        double give = THROW * share * (1.0 - near.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE));
        Vec3d away = near.getBoundingBox().getCenter().subtract(at).multiply(1.0, 0.4, 1.0);
        away = away.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, 1.0, 0.0) : away.normalize();
        near.addVelocity(away.x * give, Math.max(0.42, away.y) * give, away.z * give);
        near.velocityModified = true;
    }

    /** Breaks blocks where the config allows it. */
    private static void quarry(SpellBoltEntity bolt, ServerWorld world, Vec3d at) {
        WizardingConfig.BlockDamage allowed = WizardingCraft.config().shoreshatterBlockDamage();
        if (!(SkerryRealm.isAcademyGround(world, BlockPos.ofFloored(at)) ? allowed.insideAcademy() : allowed.outsideAcademy())) {
            return;
        }
        PlayerEntity player = bolt.getOwner() instanceof PlayerEntity owner ? owner : null;
        world.createExplosion(bolt, ModDamageTypes.source(ModDamageTypes.BLAST, bolt, bolt.getOwner()), new Quarry(player),
                at.x, at.y, at.z, QUARRY_POWER, false, player == null ? World.ExplosionSourceType.MOB : World.ExplosionSourceType.TNT,
                NO_PARTICLE, NO_PARTICLE, Registries.SOUND_EVENT.getEntry(SoundEvents.INTENTIONALLY_EMPTY));
    }

    /** Moves blocks and nothing else, and only blocks that the caster could break by hand. */
    private static final class Quarry extends ExplosionBehavior {
        private final @Nullable PlayerEntity caster;

        private Quarry(@Nullable PlayerEntity caster) {
            this.caster = caster;
        }

        @Override
        public boolean canDestroyBlock(Explosion explosion, BlockView world, BlockPos pos, BlockState state, float power) {
            return caster == null || SpellTargeting.mayChange(caster, pos);
        }

        @Override
        public boolean shouldDamage(Explosion explosion, Entity entity) {
            return false;
        }

        @Override
        public float getKnockbackModifier(Entity entity) {
            return 0.0F;
        }
    }
}
