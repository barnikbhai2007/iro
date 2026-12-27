package com.wizardingcraft.client.vfx.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.wizardingcraft.client.mixin.ParticleManagerAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.texture.TextureManager;

import java.util.Map;
import java.util.Queue;

/**
 * The layers spell motes are drawn in, first to last.
 *
 * <p>The game's particle manager keeps and ticks the motes, but they are drawn from here. Its own
 * translucent layer writes depth, which makes overlapping motes cut hard-edged holes in each other.
 * Leaving depth out has a catch: the game draws clouds and rain after its particles, and would paint
 * them over the motes. So these layers are drawn once the clouds and rain are done.
 */
public enum GlowLayer implements ParticleTextureSheet {
    /** Wide faint motes. They go under the cores, which their own halos would otherwise dim. */
    HALO,
    CORE;

    private static final float FAINTEST_CORE = 0.6F;

    static GlowLayer forOpacity(float opacity) {
        return opacity < FAINTEST_CORE ? HALO : CORE;
    }

    public static void drawAll(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        Map<ParticleTextureSheet, Queue<Particle>> particles =
                ((ParticleManagerAccessor) client.particleManager).wizardingcraft$particles();
        float tickDelta = context.tickCounter().getTickDelta(false);

        context.lightmapTextureManager().enable();
        RenderSystem.enableDepthTest();
        for (GlowLayer layer : values()) {
            Queue<Particle> motes = particles.get(layer);
            if (motes == null || motes.isEmpty()) {
                continue;
            }
            RenderSystem.setShader(GameRenderer::getParticleProgram);
            BufferBuilder buffer = layer.begin(Tessellator.getInstance(), client.getTextureManager());
            for (Particle mote : motes) {
                mote.buildGeometry(buffer, context.camera(), tickDelta);
            }
            BuiltBuffer built = buffer.endNullable();
            if (built != null) {
                BufferRenderer.drawWithGlobalProgram(built);
            }
        }
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        context.lightmapTextureManager().disable();
    }

    @SuppressWarnings("deprecation") // The atlas id. The game's own particle layers use it too.
    @Override
    public BufferBuilder begin(Tessellator tessellator, TextureManager textureManager) {
        RenderSystem.depthMask(false);
        RenderSystem.setShaderTexture(0, SpriteAtlasTexture.PARTICLE_ATLAS_TEXTURE);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        return tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR_LIGHT);
    }
}
