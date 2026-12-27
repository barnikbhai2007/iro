package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.entity.SeatEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** Every kind of entity in the mod. */
public final class ModEntities {
    public static final EntityType<SeatEntity> SEAT = register("seat", EntityType.Builder.create(SeatEntity::new, SpawnGroup.MISC)
            .dimensions(0.1F, 0.1F).passengerAttachments(0.0F).maxTrackingRange(10).disableSaving().disableSummon().makeFireImmune());

    private ModEntities() {
    }

    /** Loads this class, so everything above exists before the registries are frozen. */
    public static void register() {
        WizardingCraft.LOGGER.debug("Registered {} and all other entities", EntityType.getId(SEAT));
    }

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        return Registry.register(Registries.ENTITY_TYPE, WizardingCraft.id(name), builder.build(name));
    }
}
