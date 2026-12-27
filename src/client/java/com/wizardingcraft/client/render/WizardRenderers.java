package com.wizardingcraft.client.render;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.block.entity.MagicalCauldronBlockEntity;
import com.wizardingcraft.client.render.block.CauldronRenderer;
import com.wizardingcraft.client.render.block.ClockworkStairRenderer;
import com.wizardingcraft.client.render.block.DousedLightRenderer;
import com.wizardingcraft.client.render.block.GateRenderer;
import com.wizardingcraft.client.render.block.GlassFloatRenderer;
import com.wizardingcraft.client.render.block.GlimlightRenderer;
import com.wizardingcraft.client.render.block.GreatLampRenderer;
import com.wizardingcraft.client.render.block.HouseBannerRenderer;
import com.wizardingcraft.client.render.block.HouseDoorRenderer;
import com.wizardingcraft.client.render.block.TideColumnRenderer;
import com.wizardingcraft.client.render.block.TidewellRenderer;
import com.wizardingcraft.client.render.entity.BallRenderer;
import com.wizardingcraft.client.render.entity.BroomRenderer;
import com.wizardingcraft.client.render.entity.FlyerRenderer;
import com.wizardingcraft.client.render.entity.KeeperRenderer;
import com.wizardingcraft.client.render.entity.LanternWhaleRenderer;
import com.wizardingcraft.client.render.entity.OldFigureheadRenderer;
import com.wizardingcraft.client.render.entity.RiderCloakFeature;
import com.wizardingcraft.client.render.entity.ThunderheadRenderer;
import com.wizardingcraft.client.render.entity.creature.GalehornRenderer;
import com.wizardingcraft.client.render.entity.creature.NetSnareRenderer;
import com.wizardingcraft.client.render.entity.creature.NetcasterRenderer;
import com.wizardingcraft.client.render.entity.creature.PostPuffinRenderer;
import com.wizardingcraft.client.render.entity.creature.PuffinOnShoulderFeature;
import com.wizardingcraft.client.render.entity.creature.SaltwyrmRenderer;
import com.wizardingcraft.client.render.entity.creature.SnufferRenderer;
import com.wizardingcraft.client.render.entity.creature.WreckerRenderer;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.render.model.WizardModels;
import com.wizardingcraft.client.vfx.effect.CauldronFx;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.house.HouseClothes;
import com.wizardingcraft.item.LessonPageItem;
import com.wizardingcraft.item.artifact.GlimjarItem;
import com.wizardingcraft.registry.ModBlockEntities;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.block.Block;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.ResourceType;

/** Tells the game how to draw the mod's blocks and entities. */
public final class WizardRenderers {
    private WizardRenderers() {
    }

    public static void register() {
        ModelLoadingPlugin.register(new WizardModels());
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new Meshes());

        // Sculpted blocks have holes in their textures. Their glass goes into the translucent layer face by face.
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), ModBlocks.HEATHER, ModBlocks.BRASS_RAILING,
                ModBlocks.GLASS_FLOAT, ModBlocks.BRASS_BRAZIER, ModBlocks.BRASS_LAMP, ModBlocks.HALL_TABLE, ModBlocks.HALL_BENCH,
                ModBlocks.PLACE_SETTING, ModBlocks.FEAST_PLATTER, ModBlocks.STILLROOM_SHELF, ModBlocks.HERB_RACK,
                ModBlocks.SHIP_BELL, ModBlocks.ROPE_COIL, ModBlocks.HARBOR_CRATE, ModBlocks.GALEBALL_MAST);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), ModBlocks.SHIELDS.values().toArray(Block[]::new));
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), ModBlocks.ARMCHAIRS.values().toArray(Block[]::new));
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), ModBlocks.AWNINGS.values().toArray(Block[]::new));
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), ModBlocks.TIDE_COLUMNS.values().toArray(Block[]::new));
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), ModBlocks.KINDLING_LANTERN, ModBlocks.KINDLING_PEDESTAL, ModBlocks.CORMORANT_LECTERN,
                ModBlocks.BRASS_TELESCOPE, ModBlocks.CLOCKWORK_STAIR, ModBlocks.GREAT_LAMP, ModBlocks.TIDEGATE_STONE,
                ModBlocks.MAGICAL_CAULDRON, ModBlocks.TIDEWELL);
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.TIDEGATE_VEIL, RenderLayer.getTranslucent());
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(), ModBlocks.LEADED_SEAGLASS, ModBlocks.LEADED_SEAGLASS_PANE,
                ModBlocks.RIME_ICE);

        BlockEntityRendererFactories.register(ModBlockEntities.GLASS_FLOAT, GlassFloatRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.HOUSE_BANNER, HouseBannerRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.GATE, GateRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.HOUSE_DOOR, HouseDoorRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.CLOCKWORK_STAIR, ClockworkStairRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.GREAT_LAMP, GreatLampRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.TIDE_COLUMN, TideColumnRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.MAGICAL_CAULDRON, CauldronRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.TIDEWELL, TidewellRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.DOUSED_LIGHT, DousedLightRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.GLIMLIGHT, GlimlightRenderer::new);
        ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof MagicalCauldronBlockEntity cauldron) {
                FxStage.play(new CauldronFx(cauldron));
            }
        });

        EntityRendererRegistry.register(ModEntities.SEAT, EmptyEntityRenderer::new);
        // Drawn by BoltFx and DomeFx, which start when these entities arrive.
        EntityRendererRegistry.register(ModEntities.SPELL_BOLT, EmptyEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.SAFE_HARBOR, EmptyEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.LANTERN_WHALE, LanternWhaleRenderer::new);
        EntityRendererRegistry.register(ModEntities.OLD_FIGUREHEAD, OldFigureheadRenderer::new);
        EntityRendererRegistry.register(ModEntities.BROOM, BroomRenderer::new);
        EntityRendererRegistry.register(ModEntities.CINDER, context -> new BallRenderer<>(context, ModItems.CINDER, 1.05F, false));
        EntityRendererRegistry.register(ModEntities.STRAYSTAR, context -> new BallRenderer<>(context, ModItems.STRAYSTAR, 0.55F, true));
        EntityRendererRegistry.register(ModEntities.THUNDERHEAD, ThunderheadRenderer::new);
        EntityRendererRegistry.register(ModEntities.FLYER, FlyerRenderer::new);
        EntityRendererRegistry.register(ModEntities.THROWN_BREW, FlyingItemEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.SNUFFER, SnufferRenderer::new);
        EntityRendererRegistry.register(ModEntities.WRECKER, WreckerRenderer::new);
        EntityRendererRegistry.register(ModEntities.POST_PUFFIN, PostPuffinRenderer::new);
        EntityRendererRegistry.register(ModEntities.GALEHORN, GalehornRenderer::new);
        EntityRendererRegistry.register(ModEntities.NETCASTER, NetcasterRenderer::new);
        EntityRendererRegistry.register(ModEntities.NET_SNARE, NetSnareRenderer::new);
        EntityRendererRegistry.register(ModEntities.SALTWYRM, SaltwyrmRenderer::new);
        // The head draws all of its body.
        EntityRendererRegistry.register(ModEntities.SALTWYRM_SEGMENT, EmptyEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.MAREN_OAKE, context -> new KeeperRenderer(context, "maren_oake"));
        EntityRendererRegistry.register(ModEntities.YSOLDE_GANNET, context -> new KeeperRenderer(context, "ysolde_gannet"));
        EntityRendererRegistry.register(ModEntities.TOBIAH_FENN, context -> new KeeperRenderer(context, "tobiah_fenn"));

        // Whoever wears the robes of a House also wears its cloak, which flutters in flight.
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, features, context) -> {
            if (renderer instanceof PlayerEntityRenderer player) {
                features.register(new RiderCloakFeature<>(player, wearer -> HouseClothes.worn(wearer.getEquippedStack(EquipmentSlot.CHEST))));
                features.register(new PuffinOnShoulderFeature<>(player));
            }
        });

        ColorProviderRegistry.ITEM.register(WizardRenderers::colorOfLesson, ModItems.LESSON_PAGE);
        ModelPredicateProviderRegistry.register(ModItems.GLIMJAR, WizardingCraft.id("full"), (jar, world, holder, seed) -> GlimjarItem.isFull(jar) ? 1.0F : 0.0F);
    }

    /** The seal on a lesson page has the colour of its spell. */
    private static int colorOfLesson(ItemStack page, int layer) {
        return layer != 1 ? -1 : LessonPageItem.lessonOf(page).map(spell -> 0xFF000000 | spell.primaryColor()).orElse(-1);
    }
}
