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
}
