package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.block.entity.ClockworkStairBlockEntity;
import com.wizardingcraft.block.entity.DousedLightBlockEntity;
import com.wizardingcraft.block.entity.GateBlockEntity;
import com.wizardingcraft.block.entity.GlassFloatBlockEntity;
import com.wizardingcraft.block.entity.GlimlightBlockEntity;
import com.wizardingcraft.block.entity.GreatLampBlockEntity;
import com.wizardingcraft.block.entity.HouseBannerBlockEntity;
import com.wizardingcraft.block.entity.HouseDoorBlockEntity;
import com.wizardingcraft.block.entity.MagicalCauldronBlockEntity;
import com.wizardingcraft.block.entity.TideColumnBlockEntity;
import com.wizardingcraft.block.entity.TidewellBlockEntity;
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
    public static final BlockEntityType<TideColumnBlockEntity> TIDE_COLUMN =
            register("tide_column", TideColumnBlockEntity::new, ModBlocks.TIDE_COLUMNS.values().toArray(Block[]::new));
    public static final BlockEntityType<HouseDoorBlockEntity> HOUSE_DOOR =
            register("house_door", HouseDoorBlockEntity::new, ModBlocks.HOUSE_DOORS.values().toArray(Block[]::new));
    public static final BlockEntityType<ClockworkStairBlockEntity> CLOCKWORK_STAIR =
            register("clockwork_stair", ClockworkStairBlockEntity::new, ModBlocks.CLOCKWORK_STAIR);
    public static final BlockEntityType<GreatLampBlockEntity> GREAT_LAMP =
            register("great_lamp", GreatLampBlockEntity::new, ModBlocks.GREAT_LAMP);
    public static final BlockEntityType<MagicalCauldronBlockEntity> MAGICAL_CAULDRON =
            register("magical_cauldron", MagicalCauldronBlockEntity::new, ModBlocks.MAGICAL_CAULDRON);
    public static final BlockEntityType<TidewellBlockEntity> TIDEWELL = register("tidewell", TidewellBlockEntity::new, ModBlocks.TIDEWELL);
    public static final BlockEntityType<DousedLightBlockEntity> DOUSED_LIGHT =
            register("doused_light", DousedLightBlockEntity::new, ModBlocks.DOUSED_LIGHT);
    public static final BlockEntityType<GlimlightBlockEntity> GLIMLIGHT = register("glimlight", GlimlightBlockEntity::new, ModBlocks.GLIMLIGHT);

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
