package com.wizardingcraft.client.state;

import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.network.payload.SyncWizardDataPayload;
import com.wizardingcraft.order.MagicOrder;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * This client's copy of its own wizard data. Between packets it counts cooldowns down and glides the
 * mana bar towards the last value the server sent.
 */
public final class ClientWizardState {
    private static final float MANA_GLIDE = 0.35F;
    private static final float MANA_SNAP = 0.05F;

    private static SyncWizardDataPayload data = initial();
    private static int ticksSinceSync;
    private static boolean synced;
    private static float shownMana = data.mana();
    private static float previousShownMana = data.mana();

    private ClientWizardState() {
    }

    public static void accept(SyncWizardDataPayload payload) {
        data = payload;
        ticksSinceSync = 0;
        if (!synced) {
            synced = true;
            shownMana = payload.mana();
            previousShownMana = payload.mana();
        }
    }

    public static void tick() {
        ticksSinceSync++;
        previousShownMana = shownMana;
        float gap = data.mana() - shownMana;
        shownMana = Math.abs(gap) < MANA_SNAP ? data.mana() : shownMana + gap * MANA_GLIDE;
    }

    public static void reset() {
        data = initial();
        ticksSinceSync = 0;
        synced = false;
        shownMana = data.mana();
        previousShownMana = data.mana();
    }

    /** Whether the server has sent anything yet. False on servers without the mod. */
    public static boolean isSynced() {
        return synced;
    }

    public static Optional<MagicOrder> order() {
        return data.order();
    }

    public static float mana() {
        return data.mana();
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
        return SpellCatalog.find(data.selectedSpell()).orElse(SpellCatalog.WICKLIGHT);
    }

    public static List<Identifier> favoriteSpells() {
        return data.favoriteSpells();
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

    public static int orderPoints(MagicOrder order) {
        return data.orderPoints().getOrDefault(order, 0);
    }

    private static SyncWizardDataPayload initial() {
        return SyncWizardDataPayload.of(WizardData.createDefault(), Map.of(), 0L);
    }
}
