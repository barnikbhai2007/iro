package com.wizardingcraft.spell;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.network.payload.CastSpellPayload;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/**
 * Decides whether a requested cast happens. The client only asks: the server checks the wand, the
 * player's knowledge, the config, the cooldown and the mana, then charges for the cast.
 */
public final class SpellCastService {
    /** Cosine of the widest angle allowed between the requested aim and where the player looks. */
    private static final double MIN_AIM_AGREEMENT = 0.8;

    private SpellCastService() {
    }

    public static void handleRequest(ServerPlayerEntity player, CastSpellPayload request) {
        SpellDefinition spell = SpellCatalog.find(request.spell()).orElse(null);
        if (spell == null || !player.isAlive() || player.isSpectator()) {
            return;
        }

        ItemStack focusStack = heldFocus(player);
        CastRefusal refusal = findRefusal(player, spell, focusStack);
        if (refusal != null) {
            refuse(player, spell, refusal);
            return;
        }

        int charge = MathHelper.clamp(request.chargeTicks(), 0, spell.maxChargeTicks());
        SpellFocus focus = (SpellFocus) focusStack.getItem();
        SpellCastContext context = new SpellCastContext(
                player, spell, resolveAim(player.getRotationVector(), request.aim()), charge, focusStack, focus);

        if (SpellCastCallback.EVENT.invoker().onCast(context) == SpellCastResult.SUCCESS) {
            charge(context);
        }
    }

    private static @Nullable CastRefusal findRefusal(ServerPlayerEntity player, SpellDefinition spell, ItemStack stack) {
        if (!(stack.getItem() instanceof SpellFocus focus)) {
            return CastRefusal.NO_WAND;
        }
        WizardData data = WizardDataManager.get(player);
        if (!data.knows(spell.id())) {
            return CastRefusal.NOT_LEARNED;
        }
        if (spell.forbidden() && !player.isCreative() && !WizardingCraft.config().allowForbiddenSpellsInSurvival()) {
            return CastRefusal.FORBIDDEN;
        }
        if (data.isOnCooldown(spell.id(), player.getWorld().getTime())) {
            return CastRefusal.ON_COOLDOWN;
        }
        if (data.mana() < spell.manaCost() * focus.manaMultiplier(stack)) {
            return CastRefusal.NOT_ENOUGH_MANA;
        }
        return null;
    }

    private static void charge(SpellCastContext context) {
        SpellDefinition spell = context.spell();
        float mana = spell.manaCost() * context.focus().manaMultiplier(context.focusStack());
        int cooldown = Math.round(spell.cooldownTicks() * context.focus().cooldownMultiplier(context.focusStack(), spell));
        long now = context.world().getTime();
        WizardDataManager.update(context.caster(), data -> data.afterCast(spell.id(), mana, cooldown, now));
    }

    private static void refuse(ServerPlayerEntity player, SpellDefinition spell, CastRefusal refusal) {
        player.sendMessage(refusal.message(spell), true);
        player.playSoundToPlayer(SoundEvents.BLOCK_CANDLE_EXTINGUISH, SoundCategory.PLAYERS, 0.8F, 0.7F);
    }

    private static ItemStack heldFocus(ServerPlayerEntity player) {
        for (Hand hand : Hand.values()) {
            ItemStack stack = player.getStackInHand(hand);
            if (stack.getItem() instanceof SpellFocus) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Uses the client's aim, which is fresher than the server's copy, unless it is unusable or points
     * well away from where the player is looking.
     */
    static Vec3d resolveAim(Vec3d look, Vec3d requested) {
        double length = requested.length();
        if (!Double.isFinite(length) || length < 1.0E-4) {
            return look;
        }
        Vec3d aim = requested.multiply(1.0 / length);
        return aim.dotProduct(look) >= MIN_AIM_AGREEMENT ? aim : look;
    }
}
