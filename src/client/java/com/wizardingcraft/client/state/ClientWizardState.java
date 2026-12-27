package com.wizardingcraft.client.state;

import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.house.House;
import com.wizardingcraft.mana.ManaFlow;
import com.wizardingcraft.network.payload.FavoriteSpellPayload;
import com.wizardingcraft.network.payload.SelectSpellPayload;
import com.wizardingcraft.network.payload.SyncWizardDataPayload;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellFocus;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * This client's copy of its own wizard data. Between packets it counts cooldowns down and lets mana flow
 * by itself, and what the player picks in the wheel counts at once, before the server has heard of it.
 */
public final class ClientWizardState {
    private static final float MANA_GLIDE = 0.35F;
    private static final float MANA_SNAP = 0.05F;

    private static SyncWizardDataPayload data = initial();
    private static int ticksSinceSync;
    private static boolean synced;
    private static float shownMana = data.mana();
    private static float previousShownMana = data.mana();
    /** How long to believe in a choice the server has not confirmed. */
    private static final int PICK_PATIENCE = 40;
    private static @Nullable Identifier picked;
    private static int ticksSincePick;

    private ClientWizardState() {
    }

    public static void accept(SyncWizardDataPayload payload) {
        data = payload;
        ticksSinceSync = 0;
        if (payload.selectedSpell().equals(picked)) {
            picked = null;
        }
        if (!synced) {
            synced = true;
            shownMana = payload.mana();
            previousShownMana = payload.mana();
        }
    }

    public static void tick() {
        ticksSinceSync++;
        if (picked != null && ++ticksSincePick > PICK_PATIENCE) {
            picked = null;
        }
        previousShownMana = shownMana;
        float mana = mana();
        float gap = mana - shownMana;
        shownMana = Math.abs(gap) < MANA_SNAP ? mana : shownMana + gap * MANA_GLIDE;
    }

    public static void reset() {
        data = initial();
        ticksSinceSync = 0;
        synced = false;
        picked = null;
        shownMana = data.mana();
        previousShownMana = data.mana();
    }

    /** Whether the server has sent anything yet. False on servers without the mod. */
    public static boolean isSynced() {
        return synced;
    }

    public static Optional<House> house() {
        return data.house();
    }

    public static float mana() {
        return data.manaFlow().after(ticksSinceSync, data.mana(), data.maxMana());
    }

    public static float maxMana() {
        return data.maxMana();
    }

    /** Smoothed mana for drawing. */
    public static float shownMana(float tickDelta) {
        return MathHelper.lerp(tickDelta, previousShownMana, shownMana);
    }

    public static boolean knows(Identifier spell) {
        return data.knownSpells().contains(spell);
    }

    /** Known spells in wheel order. */
    public static List<SpellDefinition> knownSpells() {
        return SpellCatalog.all().stream().filter(spell -> knows(spell.id())).toList();
    }

    public static SpellDefinition selectedSpell() {
        return SpellCatalog.find(picked == null ? data.selectedSpell() : picked).orElse(SpellCatalog.WICKLIGHT);
    }

    /** Takes a spell in hand and tells the server. Does nothing for one the player has not learned. */
    public static void select(SpellDefinition spell) {
        if (knows(spell.id()) && ClientPlayNetworking.canSend(SelectSpellPayload.ID)) {
            picked = spell.id();
            ticksSincePick = 0;
            ClientPlayNetworking.send(new SelectSpellPayload(spell.id()));
        }
    }

    public static boolean isFavorite(SpellDefinition spell) {
        return data.favoriteSpells().contains(spell.id());
    }

    public static void setFavorite(SpellDefinition spell, boolean favorite) {
        if (knows(spell.id()) && ClientPlayNetworking.canSend(FavoriteSpellPayload.ID)) {
            ClientPlayNetworking.send(new FavoriteSpellPayload(spell.id(), favorite));
        }
    }

    /**
     * The spell that comes so many steps after the selected one. Goes through the favourites, or through
     * everything the player knows if they have none.
     */
    public static SpellDefinition neighbor(int steps) {
        List<SpellDefinition> known = knownSpells();
        List<SpellDefinition> round = known.stream().filter(ClientWizardState::isFavorite).toList();
        if (round.isEmpty()) {
            round = known;
        }
        if (round.isEmpty()) {
            return selectedSpell();
        }
        int current = round.indexOf(selectedSpell());
        // From a spell that is not a favourite, any step leads to the first or the last one.
        int next = current < 0 ? (steps > 0 ? 0 : -1) : current + steps;
        return round.get(Math.floorMod(next, round.size()));
    }

    /** Whether the server would most likely agree to cast this right now. Only decides what is shown. */
    public static boolean canCast(SpellDefinition spell, ItemStack wand) {
        return wand.getItem() instanceof SpellFocus focus && knows(spell.id()) && cooldownFraction(spell.id(), 0.0F) <= 0.0F
                && mana() >= costOf(spell, wand, focus);
    }

    /** What a spell takes from the bar when it is cast with this wand. */
    public static float costOf(SpellDefinition spell, ItemStack wand) {
        return wand.getItem() instanceof SpellFocus focus ? costOf(spell, wand, focus) : spell.manaCost();
    }

    private static float costOf(SpellDefinition spell, ItemStack wand, SpellFocus focus) {
        return spell.manaCost() * focus.manaMultiplier(wand);
    }

    /** How much of a spell's cooldown is left, from 1 just after casting to 0 when ready. */
    public static float cooldownFraction(Identifier spell, float tickDelta) {
        SyncWizardDataPayload.Cooldown cooldown = data.cooldowns().get(spell);
        if (cooldown == null || cooldown.totalTicks() <= 0) {
            return 0.0F;
        }
        float remaining = cooldown.remainingTicks() - ticksSinceSync - tickDelta;
        return MathHelper.clamp(remaining / cooldown.totalTicks(), 0.0F, 1.0F);
    }

    public static int housePoints(House house) {
        return data.housePoints().getOrDefault(house, 0);
    }

    private static SyncWizardDataPayload initial() {
        return SyncWizardDataPayload.of(WizardData.createDefault(), ManaFlow.STILL, Map.of(), 0L);
    }
}
