package com.wizardingcraft.spell;

import net.minecraft.item.ItemStack;

/** An item that can channel magic. Spells can only be cast while holding one. */
public interface SpellFocus {
    /** Multiplies the mana a spell costs. Below 1 is cheaper. */
    float manaMultiplier(ItemStack stack);

    /** Multiplies a spell's cooldown. Below 1 is faster. */
    float cooldownMultiplier(ItemStack stack, SpellDefinition spell);

    /** Multiplies the speed of bolts. */
    float velocityMultiplier(ItemStack stack);

    /** Multiplies damage, healing and knockback. */
    float powerMultiplier(ItemStack stack, SpellDefinition spell);

    /** Multiplies the size of what a spell looks like, without changing what it does. */
    default float brilliance(ItemStack stack) {
        return 1.0F;
    }

    /** How often it pushes by itself when two spells clash, per second. The caster's own clicks come on top. */
    default float clashPushes(ItemStack stack) {
        return 0.0F;
    }

    /** Ticks added to how long a spell can be held. */
    default int extraHoldTicks(ItemStack stack, SpellDefinition spell) {
        return 0;
    }
}
