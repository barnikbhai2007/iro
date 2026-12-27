package com.wizardingcraft.client.render.model;

import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.Mesh;
import net.fabricmc.fabric.api.renderer.v1.mesh.MeshBuilder;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;

import java.util.List;
import java.util.function.Supplier;

/**
 * A sculpted model with faces that burn by themselves or let light through. The game's model files
 * have no word for either, so tools/assetgen/model.py marks such faces with a tint number.
 */
public final class GlowingModel extends ForwardingBakedModel {
    private static final int GLOW = 15;
    private static final int GLASS = 14;
    private static final int NO_TINT = -1;

    private final Mesh mesh;

    private GlowingModel(BakedModel model, Mesh mesh) {
        this.wrapped = model;
        this.mesh = mesh;
    }

    /** Returns the model itself if none of its faces are marked. */
    static BakedModel wrap(BakedModel model, Renderer renderer) {
        TriState shadows = model.useAmbientOcclusion() ? TriState.DEFAULT : TriState.FALSE;
        RenderMaterial plain = renderer.materialFinder().ambientOcclusion(shadows).find();
        RenderMaterial unshaded = renderer.materialFinder().ambientOcclusion(shadows).disableDiffuse(true).find();
        RenderMaterial glass = renderer.materialFinder().ambientOcclusion(shadows).blendMode(BlendMode.TRANSLUCENT).find();
        RenderMaterial glow = renderer.materialFinder().ambientOcclusion(TriState.FALSE).disableDiffuse(true).emissive(true).find();
        MeshBuilder builder = renderer.meshBuilder();
        QuadEmitter emitter = builder.getEmitter();
        boolean marked = false;
        for (Direction side : sides()) {
            for (BakedQuad quad : quads(model, side)) {
                int mark = quad.getColorIndex();
                emitter.fromVanilla(quad, mark == GLOW ? glow : mark == GLASS ? glass : quad.hasShade() ? plain : unshaded, side);
                if (mark == GLOW || mark == GLASS) {
                    emitter.colorIndex(NO_TINT);
                    marked = true;
                }
                emitter.emit();
            }
        }
        return marked ? new GlowingModel(model, builder.build()) : model;
    }

    /** The six sides, and null for faces that no neighbour can cover. */
    private static Direction[] sides() {
        Direction[] all = Direction.values();
        Direction[] sides = new Direction[all.length + 1];
        System.arraycopy(all, 0, sides, 0, all.length);
        return sides;
    }

    private static List<BakedQuad> quads(BakedModel model, Direction side) {
        return model.getQuads(null, side, Random.create(0L));
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockRenderView world, BlockState state, BlockPos pos, Supplier<Random> random, RenderContext context) {
        mesh.outputTo(context.getEmitter());
    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<Random> random, RenderContext context) {
        mesh.outputTo(context.getEmitter());
    }
}
