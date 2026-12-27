package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.entity.attribute.ClampedEntityAttribute;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;

/** What a player's magic is worth. Robes, Houses and drinks change these the way armour changes toughness. */
public final class ModAttributes {
    public static final double BASE_MAX_MANA = 100.0;
    public static final double BASE_MANA_REGENERATION = 12.0;

    public static final RegistryEntry<EntityAttribute> MAX_MANA = register("max_mana", BASE_MAX_MANA, 1.0, 1_000.0);
    /** Mana per second, once a player has not cast for a moment. */
    public static final RegistryEntry<EntityAttribute> MANA_REGENERATION = register("mana_regeneration", BASE_MANA_REGENERATION, 0.0, 1_000.0);
    /** Whose face somebody wears after a Mummer's Draught. 0 is their own. */
    public static final RegistryEntry<EntityAttribute> DISGUISE = register("disguise", 0.0, 0.0, 64.0);

    private ModAttributes() {
    }

    /** Loads this class, so everything above exists before the registries are frozen. */
    public static void register() {
        WizardingCraft.LOGGER.debug("Registered {} and {}", MAX_MANA.getIdAsString(), MANA_REGENERATION.getIdAsString());
    }

    public static void addTo(DefaultAttributeContainer.Builder player) {
        player.add(MAX_MANA).add(MANA_REGENERATION).add(DISGUISE);
    }

    private static RegistryEntry<EntityAttribute> register(String name, double base, double min, double max) {
        String key = "attribute." + WizardingCraft.MOD_ID + "." + name;
        return Registry.registerReference(Registries.ATTRIBUTE, WizardingCraft.id(name),
                new ClampedEntityAttribute(key, base, min, max).setTracked(true));
    }
}
