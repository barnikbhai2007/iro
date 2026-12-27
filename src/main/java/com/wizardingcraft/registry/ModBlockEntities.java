package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.block.entity.GateBlockEntity;
import com.wizardingcraft.block.entity.GlassFloatBlockEntity;
import com.wizardingcraft.block.entity.HouseBannerBlockEntity;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** Blocks that need more than a block state: moving parts, or something to remember. */
public final class ModBlockEntities {
    public static final BlockEntityType<GlassFloatBlockEntity> GLASS_FLOAT =
            register("glass_float", GlassFloatBlockEntity::new, ModBlocks.GLASS_FLOAT);
    public static final BlockEntityType<HouseBannerBlockEntity> HOUSE_BANNER =
            register("house_banner", HouseBannerBlockEntity::new, ModBlocks.BANNERS.values().toArray(Block[]::new));
    public static final BlockEntityType<GateBlockEntity> GATE =
            register("gate", GateBlockEntity::new, ModBlocks.GATES.values().toArray(Block[]::new));

    private ModBlockEntities() {
    }

    /** Loads this class, so everything above exists before the registries are frozen. */
    public static void register() {
        WizardingCraft.LOGGER.debug("Registered {} and all other block entities", BlockEntityType.getId(GLASS_FLOAT));
    }

    private static <T extends BlockEntity> BlockEntityType<T> register(String name, BlockEntityType.BlockEntityFactory<T> make, Block... blocks) {
        return Registry.register(Registries.BLOCK_ENTITY_TYPE, WizardingCraft.id(name), BlockEntityType.Builder.create(make, blocks).build(null));
    }
}
