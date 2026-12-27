package com.wizardingcraft.client.render.model;

import com.wizardingcraft.WizardingCraft;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BasicBakedModel;
import net.minecraft.util.Identifier;

/** Swaps the mod's own models for ones that can glow, as they are loaded. */
public final class WizardModels implements ModelLoadingPlugin {
    private static final Identifier TIDEGLASS_BLOCK = WizardingCraft.id("block/tideglass");
    private static final Identifier TIDEGLASS_ITEM = WizardingCraft.id("tideglass");

    @Override
    public void onInitializeModelLoader(Context plugin) {
        plugin.modifyModelAfterBake().register(ModelModifier.WRAP_PHASE, (model, context) -> {
            Identifier id = context.resourceId() != null ? context.resourceId() : context.topLevelId().id();
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            boolean ours = id.getNamespace().equals(WizardingCraft.MOD_ID) && model instanceof BasicBakedModel;
            return ours && renderer != null ? replace(id, model, renderer) : model;
        });
    }

    private static BakedModel replace(Identifier id, BakedModel model, Renderer renderer) {
        return id.equals(TIDEGLASS_BLOCK) || id.equals(TIDEGLASS_ITEM) ? new TideglassModel(model, renderer) : GlowingModel.wrap(model, renderer);
    }
}
