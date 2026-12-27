package com.wizardingcraft;

import com.wizardingcraft.config.ConfigManager;
import com.wizardingcraft.config.WizardingConfig;
import com.wizardingcraft.data.WizardAttachments;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.network.WizardingNetworking;
import com.wizardingcraft.registry.ModBlockEntities;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.sorting.SortingService;
import com.wizardingcraft.travel.TidewellTravelService;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entrypoint. Runs on dedicated servers and on clients, before the client entrypoint. */
public final class WizardingCraft implements ModInitializer {
    public static final String MOD_ID = "wizardingcraft";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static WizardingConfig config = WizardingConfig.DEFAULT;

    @Override
    public void onInitialize() {
        config = ConfigManager.load(FabricLoader.getInstance().getConfigDir());

        ModBlocks.register();
        ModBlockEntities.register();
        ModEntities.register();
        WizardAttachments.register();
        WizardingNetworking.registerPayloadTypes();
        WizardingNetworking.registerServerReceivers();

        WizardDataManager.registerLifecycle();
        SortingService.registerLifecycle();
        TidewellTravelService.registerLifecycle();

        LOGGER.info("The lamps of Skerrywick are lit");
    }

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    public static WizardingConfig config() {
        return config;
    }
}
