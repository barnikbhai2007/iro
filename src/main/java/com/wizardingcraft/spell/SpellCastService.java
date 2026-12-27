package com.wizardingcraft.spell;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.effect.RestraintEffect;
import com.wizardingcraft.house.HousePerks;
import com.wizardingcraft.network.payload.CastSpellPayload;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.clash.SpellClashes;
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
    /** Mouse wheel steps taken from one packet. */
    private static final int MAX_SCROLL = 16;

    private static final SoundMix FIZZLE = SoundMix.of(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.25F, 1.8F)
            .and(SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, 0.6F, 0.6F);

    private SpellCastService() {
    }

    /** The use key went down. */
    public static void handlePress(ServerPlayerEntity player, CastSpellPayload request) {
        SpellDefinition spell = SpellCatalog.find(request.spell()).orElse(null);
        if (spell == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (SpellClashes.push(player)) {
            return;
        }
        // A client that starts again without letting go has lost track of things.
        HeldSpells.end(player, null);

        ItemStack focusStack = heldFocus(player);
        CastRefusal refusal = findRefusal(player, spell, focusStack);
        if (refusal != null) {
            refuse(player, spell, refusal);
            return;
        }

        SpellFocus focus = (SpellFocus) focusStack.getItem();
        SpellCastContext context = new SpellCastContext(
                player, spell, resolveAim(player.getRotationVector(), request.aim()), 0, focusStack.copy(), focus);

        SpellCastResult answer = SpellCastCallback.EVENT.invoker().onCast(context);
        if (answer != SpellCastResult.PASS) {
            settle(context, answer);
            return;
        }
        switch (SpellEffects.of(spell)) {
            case SpellEffect.Tap tap -> settle(context, tap.cast(context));
            case SpellEffect.Channel channel -> begin(context, channel);
            case SpellEffect.Charge charge -> HeldSpells.start(charge, charge.gather(context), context);
        }
    }

    private static void begin(SpellCastContext context, SpellEffect.Channel channel) {
        HeldSpell held = channel.begin(context);
        if (held == null) {
            settle(context, SpellCastResult.FIZZLE);
            return;
        }
        float mana = manaFor(context);
        // The cooldown starts once they let go.
        WizardDataManager.update(context.caster(), data -> data.withMana(data.mana() - mana));
        HeldSpells.start(channel, held, context);
        WizardDataManager.sync(context.caster());
    }

    /** The use key came up, or the wand was put away. */
    public static void handleRelease(ServerPlayerEntity player, Vec3d aim) {
        HeldSpells.end(player, resolveAim(player.getRotationVector(), aim));
    }

    public static void handleScroll(ServerPlayerEntity player, int steps) {
        HeldSpells.scroll(player, MathHelper.clamp(steps, -MAX_SCROLL, MAX_SCROLL));
    }

    /** Takes what a finished cast costs and shows that it happened. */
    static void settle(SpellCastContext context, SpellCastResult result) {
        switch (result) {
            case SUCCESS -> {
                flourish(context);
                pay(context, manaFor(context));
            }
            case FREE -> pay(context, 0.0F);
            case FIZZLE -> fizzle(context);
            case PASS -> throw new IllegalArgumentException(context.spell().id() + " was not handled");
        }
    }

    /** Starts the cooldown of a spell that has been let go. */
    static void rest(SpellCastContext context) {
        pay(context, 0.0F);
    }

    private static void pay(SpellCastContext context, float mana) {
        SpellDefinition spell = context.spell();
        int cooldown = Math.round(spell.cooldownTicks() * context.focus().cooldownMultiplier(context.focusStack(), spell)
                * HousePerks.restFactor(context.caster(), spell));
        long now = context.world().getTime();
        WizardDataManager.update(context.caster(), data -> data.afterCast(spell.id(), mana, cooldown, now));
    }

    private static float manaFor(SpellCastContext context) {
        return context.spell().manaCost() * context.focus().manaMultiplier(context.focusStack());
    }

    /** Light at the wand tip, and the caster's arm coming up behind it. */
    private static void flourish(SpellCastContext context) {
        SpellVfx.broadcast(context.world(), SpellVfxPayload.builder(VfxType.CAST, VfxPoint.wandOf(context.caster()))
                .target(context.ahead(4.0)).colorsOf(context.spell()).intensity(context.brilliance()).ticks(9).build());
    }

    private static void fizzle(SpellCastContext context) {
        FIZZLE.playOn(context.caster());
        SpellVfx.broadcast(context.world(), SpellVfxPayload.builder(VfxType.FIZZLE, VfxPoint.wandOf(context.caster()))
                .target(context.ahead(4.0)).colorsOf(context.spell()).ticks(8).build());
    }

    /** Something about the player themselves that keeps them from casting anything. */
    static @Nullable CastRefusal findHindrance(ServerPlayerEntity player) {
        if (!player.isAlive() || player.isSpectator() || !(heldFocus(player).getItem() instanceof SpellFocus)) {
            return CastRefusal.NO_WAND;
        }
        return RestraintEffect.holds(player) ? CastRefusal.STILLED : null;
    }

    /** Whether this player is there, on their feet, free to move and holding a wand. */
    public static boolean isReady(ServerPlayerEntity player) {
        return !player.isRemoved() && !player.isDisconnected() && findHindrance(player) == null;
    }

    /** Whether the rest of a spell can still happen, a moment after its beginning. */
    public static boolean canStillCast(SpellCastContext cast) {
        return isReady(cast.caster()) && !SpellClashes.isClashing(cast.caster())
                && ItemStack.areItemsAndComponentsEqual(heldFocus(cast.caster()), cast.focusStack());
    }

    private static @Nullable CastRefusal findRefusal(ServerPlayerEntity player, SpellDefinition spell, ItemStack stack) {
        CastRefusal hindrance = findHindrance(player);
        if (hindrance != null) {
            return hindrance;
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
        // A held spell with no price of its own still needs enough to last a moment.
        float needed = Math.max(spell.manaCost(), spell.manaPerSecond() * 0.25F) * ((SpellFocus) stack.getItem()).manaMultiplier(stack);
        return data.mana() < needed ? CastRefusal.NOT_ENOUGH_MANA : null;
    }

    private static void refuse(ServerPlayerEntity player, SpellDefinition spell, CastRefusal refusal) {
        player.sendMessage(refusal.message(spell), true);
        player.playSoundToPlayer(SoundEvents.BLOCK_CANDLE_EXTINGUISH, SoundCategory.PLAYERS, 0.8F, 0.7F);
    }

    static float manaOf(ServerPlayerEntity player) {
        return WizardDataManager.get(player).mana();
    }

    /** The wand a player would cast with: the one in their main hand, or else the one in the other. */
    public static ItemStack heldFocus(ServerPlayerEntity player) {
        for (Hand hand : Hand.values()) {
            ItemStack stack = player.getStackInHand(hand);
            if (stack.getItem() instanceof SpellFocus) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** How bright spells look from the wand this player is holding. */
    public static float brillianceOf(ServerPlayerEntity player) {
        ItemStack stack = heldFocus(player);
        return stack.getItem() instanceof SpellFocus focus ? focus.brilliance(stack) : 1.0F;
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
