package com.wizardingcraft.house;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModAttributes;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributeModifier.Operation;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What each House gives its members, for good. */
public final class HousePerks {
    public static final float KILN_DAMAGE = 1.15F;
    /** Two hearts. */
    public static final double KILN_HEARTS = 4.0;
    public static final float BRIAR_DURATION = 1.2F;
    public static final float BRIAR_REST = 0.7F;
    public static final double COMET_MANA = 30.0;
    public static final double COMET_REGENERATION = 0.2;
    /** A quarter more defence means that four fifths of the damage come through. */
    public static final float TIDE_DAMAGE = 1.0F / 1.25F;

    private static final Identifier PERK = WizardingCraft.id("house_perk");
    private static final int LOOKS_EVERY = 5;
    private static final float LOW = 0.5F;
    private static final float SAFE = 0.8F;
    /** The hearts come back filled at most this often. */
    private static final long EMBERS_REST = 900L;

    private static final Map<UUID, Long> EMBERS = new HashMap<>();

    private HousePerks() {
    }

    public static void registerLifecycle() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> refresh(handler.getPlayer()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> refresh(player));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % LOOKS_EVERY == 0) {
                server.getPlayerManager().getPlayerList().forEach(HousePerks::kindleHearts);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> EMBERS.clear());
    }

    public static boolean isMember(LivingEntity entity, House house) {
        return entity instanceof ServerPlayerEntity player && WizardDataManager.get(player).house().filter(house::equals).isPresent();
    }

    /** Brings a player's attributes in line with their House. */
    public static void refresh(ServerPlayerEntity player) {
        boolean comet = isMember(player, House.COMET);
        grant(player, ModAttributes.MAX_MANA, comet, COMET_MANA, Operation.ADD_VALUE);
        grant(player, ModAttributes.MANA_REGENERATION, comet, COMET_REGENERATION, Operation.ADD_MULTIPLIED_BASE);
        if (isMember(player, House.TIDE)) {
            player.removeStatusEffect(StatusEffects.POISON);
            player.removeStatusEffect(StatusEffects.HUNGER);
        }
        if (!isMember(player, House.KILN)) {
            grant(player, EntityAttributes.GENERIC_MAX_HEALTH, false, KILN_HEARTS, Operation.ADD_VALUE);
        }
    }

    private static void grant(ServerPlayerEntity player, RegistryEntry<EntityAttribute> attribute, boolean wanted, double amount, Operation operation) {
        EntityAttributeInstance instance = player.getAttributeInstance(attribute);
        if (instance != null && instance.hasModifier(PERK) != wanted) {
            if (wanted) {
                instance.addPersistentModifier(new EntityAttributeModifier(PERK, amount, operation));
            } else {
                instance.removeModifier(PERK);
            }
        }
    }

    /** Members of Kiln burn hotter when it gets tight: two more hearts below half of their health. */
    private static void kindleHearts(ServerPlayerEntity player) {
        EntityAttributeInstance health = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health == null || !player.isAlive() || !isMember(player, House.KILN)) {
            return;
        }
        boolean burning = health.hasModifier(PERK);
        double usual = health.getValue() - (burning ? KILN_HEARTS : 0.0);
        if (!burning && player.getHealth() < usual * LOW) {
            grant(player, EntityAttributes.GENERIC_MAX_HEALTH, true, KILN_HEARTS, Operation.ADD_VALUE);
            long now = player.getServerWorld().getTime();
            Long last = EMBERS.get(player.getUuid());
            if (last == null || now - last > EMBERS_REST || now < last) {
                EMBERS.put(player.getUuid(), now);
                player.heal((float) KILN_HEARTS);
                SpellVfx.broadcast(player.getServerWorld(), SpellVfxPayload.builder(VfxType.HELIX, VfxPoint.on(player, 0.0))
                        .colors(House.KILN.baseColor(), House.KILN.lightColor()).intensity(0.9F).ticks(26).build());
                SoundMix.of(SoundEvents.ITEM_FIRECHARGE_USE, 0.7F, 0.7F).and(SoundEvents.ENTITY_WARDEN_HEARTBEAT, 1.0F, 1.3F).playOn(player);
            }
        } else if (burning && player.getHealth() > usual * SAFE) {
            grant(player, EntityAttributes.GENERIC_MAX_HEALTH, false, KILN_HEARTS, Operation.ADD_VALUE);
        }
    }

    /** What is left of a blow, or added to it, once the Houses of both sides have had their say. */
    public static float adjustDamage(LivingEntity victim, DamageSource source, float amount) {
        float adjusted = amount;
        if (ModDamageTypes.isSpell(source) && source.getAttacker() instanceof LivingEntity caster && isMember(caster, House.KILN)) {
            adjusted *= KILN_DAMAGE;
        }
        if (isMember(victim, House.TIDE) && !source.isIn(DamageTypeTags.BYPASSES_RESISTANCE)) {
            adjusted *= TIDE_DAMAGE;
        }
        return adjusted;
    }

    /** Good brews last longer in Briar. */
    public static StatusEffectInstance adjustEffect(LivingEntity drinker, StatusEffectInstance effect) {
        if (effect.isInfinite() || effect.isAmbient() || !effect.getEffectType().value().isBeneficial() || !isMember(drinker, House.BRIAR)) {
            return effect;
        }
        return new StatusEffectInstance(effect.getEffectType(), Math.round(effect.getDuration() * BRIAR_DURATION), effect.getAmplifier(),
                false, effect.shouldShowParticles(), effect.shouldShowIcon());
    }

    /** Poison and hunger run off members of Tide like water. */
    public static boolean shrugsOff(LivingEntity entity, StatusEffectInstance effect) {
        return (effect.equals(StatusEffects.POISON) || effect.equals(StatusEffects.HUNGER)) && isMember(entity, House.TIDE);
    }

    /** Members of Briar need less rest after the sharpest spells. */
    public static float restFactor(ServerPlayerEntity caster, SpellDefinition spell) {
        return (spell.id().getPath().equals("thresher") || spell.forbidden()) && isMember(caster, House.BRIAR) ? BRIAR_REST : 1.0F;
    }
}
