package com.wizardingcraft.client.render;

import com.wizardingcraft.client.render.block.GateRenderer;
import com.wizardingcraft.client.render.block.GlassFloatRenderer;
import com.wizardingcraft.client.render.block.HouseBannerRenderer;
import com.wizardingcraft.client.render.entity.BallRenderer;
import com.wizardingcraft.client.render.entity.BroomRenderer;
import com.wizardingcraft.client.render.entity.FlyerRenderer;
import com.wizardingcraft.client.render.entity.LanternWhaleRenderer;
import com.wizardingcraft.client.render.entity.OldFigureheadRenderer;
import com.wizardingcraft.client.render.entity.ThunderheadRenderer;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.render.model.WizardModels;
import com.wizardingcraft.item.LessonPageItem;
import com.wizardingcraft.registry.ModBlockEntities;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.block.Block;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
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
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(), ModBlocks.LEADED_SEAGLASS, ModBlocks.LEADED_SEAGLASS_PANE,
                ModBlocks.RIME_ICE);

        BlockEntityRendererFactories.register(ModBlockEntities.GLASS_FLOAT, GlassFloatRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.HOUSE_BANNER, HouseBannerRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.GATE, GateRenderer::new);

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

        ColorProviderRegistry.ITEM.register(WizardRenderers::colorOfLesson, ModItems.LESSON_PAGE);
    }

    /** The seal on a lesson page has the colour of its spell. */
    private static int colorOfLesson(ItemStack page, int layer) {
        return layer != 1 ? -1 : LessonPageItem.lessonOf(page).map(spell -> 0xFF000000 | spell.primaryColor()).orElse(-1);
    }
}
