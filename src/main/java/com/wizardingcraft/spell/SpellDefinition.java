package com.wizardingcraft.spell;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.Locale;

/**
 * The fixed numbers of one spell. Wand and House bonuses are applied on top when it is cast.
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

    private static final float TICKS_PER_SECOND = 20.0F;

    public String translationKey() {
        return Util.createTranslationKey("spell", id);
    }

    /** The name in the spell's own colour. */
    public MutableText displayName() {
        return Text.translatable(translationKey()).withColor(primaryColor);
    }

    /** One line on what the spell does. */
    public MutableText description() {
        return Text.translatable(translationKey() + ".description");
    }

    /** For example "15 mana" or "12 mana, then 6 each second". */
    public MutableText costLine() {
        if (manaPerSecond <= 0.0F) {
            return Text.translatable("tooltip.wizardingcraft.spell.cost", number(manaCost));
        }
        return manaCost <= 0.0F
                ? Text.translatable("tooltip.wizardingcraft.spell.cost.held", number(manaPerSecond))
                : Text.translatable("tooltip.wizardingcraft.spell.cost.then_held", number(manaCost), number(manaPerSecond));
    }

    /** For example "2.5 s cooldown". */
    public MutableText cooldownLine() {
        return Text.translatable("tooltip.wizardingcraft.spell.cooldown", number(cooldownTicks / TICKS_PER_SECOND));
    }

    /** The price in as few characters as possible, such as "12 + 6/s". */
    public String shortCost() {
        if (manaPerSecond <= 0.0F) {
            return number(manaCost);
        }
        return (manaCost <= 0.0F ? "" : number(manaCost) + " + ") + number(manaPerSecond) + "/s";
    }

    /** Seconds until it can be cast again, or how long that takes if it is ready now. */
    public String shortCooldown(float left) {
        return String.format(Locale.ROOT, "%.1f s", cooldownTicks * (left > 0.0F ? left : 1.0F) / TICKS_PER_SECOND);
    }

    /** Leaves out a fraction of zero, so that 15 does not read as 15.0. */
    private static String number(float value) {
        return value == Math.rint(value) ? Integer.toString((int) value) : Float.toString(value);
    }

    static Builder builder(String path, SpellPage page) {
        return new Builder(WizardingCraft.id(path), page);
    }

    static final class Builder {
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
