package com.wizardingcraft.spell;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/**
 * The fixed numbers of one spell. Wand and Order bonuses are applied on top when it is cast.
 *
 * @param manaCost       mana taken when the cast begins
 * @param manaPerSecond  upkeep while channelled, zero for every other mode
 * @param cooldownTicks  rest before the same spell can be cast again
 * @param windupTicks    delay between a successful cast and the effect
 * @param maxChargeTicks longest useful hold, zero unless the mode is {@link CastMode#CHARGE}
 * @param starter        whether new players already know it
 * @param forbidden      whether {@code allowForbiddenSpellsInSurvival} applies to it
 */
public record SpellDefinition(
        Identifier id,
        SpellPage page,
        CastMode mode,
        float manaCost,
        float manaPerSecond,
        int cooldownTicks,
        int windupTicks,
        int maxChargeTicks,
        int primaryColor,
        int secondaryColor,
        boolean starter,
        boolean forbidden) {

    public MutableText displayName() {
        return Text.translatable(Util.createTranslationKey("spell", id)).withColor(primaryColor);
    }

    static Builder builder(String path, SpellPage page) {
        return new Builder(WizardingCraft.id(path), page);
    }

    static final class Builder {
        private static final float TICKS_PER_SECOND = 20.0F;

        private final Identifier id;
        private final SpellPage page;
        private CastMode mode = CastMode.TAP;
        private float manaCost;
        private float manaPerSecond;
        private int cooldownTicks;
        private int windupTicks;
        private int maxChargeTicks;
        private int primaryColor = 0xFFFFFF;
        private int secondaryColor = 0xFFFFFF;
        private boolean starter;
        private boolean forbidden;

        private Builder(Identifier id, SpellPage page) {
            this.id = id;
            this.page = page;
        }

        Builder mana(float cost) {
            this.manaCost = cost;
            return this;
        }

        Builder cooldown(float seconds) {
            this.cooldownTicks = ticks(seconds);
            return this;
        }

        Builder windup(float seconds) {
            this.windupTicks = ticks(seconds);
            return this;
        }

        Builder channel(float manaPerSecond) {
            this.mode = CastMode.CHANNEL;
            this.manaPerSecond = manaPerSecond;
            return this;
        }

        Builder charge(float maxSeconds) {
            this.mode = CastMode.CHARGE;
            this.maxChargeTicks = ticks(maxSeconds);
            return this;
        }

        Builder colors(int primary, int secondary) {
            this.primaryColor = primary;
            this.secondaryColor = secondary;
            return this;
        }

        Builder starter() {
            this.starter = true;
            return this;
        }

        Builder forbidden() {
            this.forbidden = true;
            return this;
        }

        SpellDefinition build() {
            return new SpellDefinition(id, page, mode, manaCost, manaPerSecond, cooldownTicks, windupTicks,
                    maxChargeTicks, primaryColor, secondaryColor, starter, forbidden);
        }

        private static int ticks(float seconds) {
            return Math.round(seconds * TICKS_PER_SECOND);
        }
    }
}
