package com.wizardingcraft;

import com.wizardingcraft.broom.BroomCalling;
import com.wizardingcraft.command.WizCommand;
import com.wizardingcraft.config.ConfigManager;
import com.wizardingcraft.config.WizardingConfig;
import com.wizardingcraft.data.WizardAttachments;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.effect.FairwindEffect;
import com.wizardingcraft.effect.RestraintEffect;
import com.wizardingcraft.galeball.Carrying;
import com.wizardingcraft.galeball.Matches;
import com.wizardingcraft.house.HousePerks;
import com.wizardingcraft.item.artifact.EbbMemory;
import com.wizardingcraft.item.artifact.FogweaveMantleItem;
import com.wizardingcraft.mana.ManaEngine;
import com.wizardingcraft.network.WizardingNetworking;
import com.wizardingcraft.post.PuffinPost;
import com.wizardingcraft.registry.ModAttributes;
import com.wizardingcraft.registry.ModBlockEntities;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.registry.ModCriteria;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.registry.ModLoot;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.showcase.CinematicSky;
import com.wizardingcraft.sorting.SortingService;
import com.wizardingcraft.spell.HeldSpells;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.clash.SpellClashes;
import com.wizardingcraft.spell.effect.Wicklights;
import com.wizardingcraft.travel.TidewellTravelService;
import com.wizardingcraft.world.SkerryRealm;
import com.wizardingcraft.world.build.Constructions;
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

        ModAttributes.register();
        ModStatusEffects.register();
        ModComponents.register();
        ModBlocks.register();
        ModBlockEntities.register();
        ModEntities.register();
        ModItems.register();
        ModLoot.register();
        ModCriteria.register();
        WizardAttachments.register();
        WizardingNetworking.registerPayloadTypes();
        WizardingNetworking.registerServerReceivers();

        RestraintEffect.registerRestraints();
        FairwindEffect.registerLuck();
        FogweaveMantleItem.registerShimmer();
        EbbMemory.registerLifecycle();
        SpellTimers.registerLifecycle();
        HeldSpells.registerLifecycle();
        SpellClashes.registerLifecycle();
        Wicklights.registerLifecycle();
        BroomCalling.registerLifecycle();
        Constructions.registerLifecycle();
        Carrying.registerLifecycle();
        Matches.registerLifecycle();
        // Before the mana, so that it is reckoned with what the House adds.
        HousePerks.registerLifecycle();
        ManaEngine.registerLifecycle();
        // Last of those that change player data, so that what they change is sent in the same tick.
        WizardDataManager.registerLifecycle();
        SortingService.registerLifecycle();
        PuffinPost.registerLifecycle();
        TidewellTravelService.registerLifecycle();
        SkerryRealm.registerLifecycle();
        CinematicSky.registerLifecycle();
        WizCommand.register();

        LOGGER.info("The lamps of Skerrywick are lit");
    }

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    public static WizardingConfig config() {
        return config;
    }
}
