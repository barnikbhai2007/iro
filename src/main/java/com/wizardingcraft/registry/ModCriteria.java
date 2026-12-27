package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.advancement.DeedCriterion;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** What advancements can ask for. */
public final class ModCriteria {
    public static final DeedCriterion DEED = Registry.register(Registries.CRITERION, WizardingCraft.id("deed"), new DeedCriterion());

    private ModCriteria() {
    }

    /** Loads this class, which registers everything in it. */
    public static void register() {
        WizardingCraft.LOGGER.debug("Registered criteria");
    }
}
