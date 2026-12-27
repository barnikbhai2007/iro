package com.wizardingcraft.client.vfx.engine;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

import java.util.Locale;

/**
 * The effect textures. Within a blend they are drawn in this order. Bare light is smooth, everything with a
 * shape shows its pixels like the rest of the game.
 *
 * <p>Both render layers use the game's own shaders: the beacon beam's for {@link Blend#BODY} and the
 * spider eyes' for {@link Blend#GLOW}. Neither cuts off faint pixels. {@link ShaderPacks Shader packs}
 * make both of them shine, which is right for a glow but not for smoke. So with a pack the bodies are
 * drawn as particles.
 */
public enum FxTexture {
    SCORCH, CRACKS, HOARFROST,
    SMOKE(4, 4), WISP, SOFT(true),
    CAUSTICS, FACETS, FROST, PLAIN, RUNES,
    CIRCLE_OUTER, CIRCLE_COMPASS, CIRCLE_WARD, CIRCLE_HARBOR, CIRCLE_LOCK, CIRCLE_TIDE, CIRCLE_STRIKE,
    RING, CURTAIN, SHAFT(true), FLAME(4, 4), FIREBALL(4, 4),
    BEAM, STRAND, CRESCENT,
    SHAPES(8, 2), SPARK, GLOW(true), FLARE;

    private static final int BUFFER_BYTES = 1536;

    private final int columns;
    private final int rows;
    private final RenderLayer body;
    private final RenderLayer bodyInPacks;
    private final RenderLayer glow;

    FxTexture() {
        this(1, 1, false);
    }

    FxTexture(boolean smooth) {
        this(1, 1, smooth);
    }

    FxTexture(int columns, int rows) {
        this(columns, rows, false);
    }

    FxTexture(int columns, int rows, boolean smooth) {
        this.columns = columns;
        this.rows = rows;
        String name = name().toLowerCase(Locale.ROOT);
        Identifier file = WizardingCraft.id("textures/fx/" + name + ".png");
        this.body = layer("fx_body_" + name, file, smooth, VertexFormats.POSITION_COLOR_TEXTURE_LIGHT_NORMAL,
                RenderPhase.BEACON_BEAM_PROGRAM, RenderPhase.TRANSLUCENT_TRANSPARENCY, true);
        this.bodyInPacks = layer("fx_pack_body_" + name, file, smooth, VertexFormats.POSITION_TEXTURE_COLOR_LIGHT,
                new RenderPhase.ShaderProgram(GameRenderer::getParticleProgram), RenderPhase.TRANSLUCENT_TRANSPARENCY, true);
        this.glow = layer("fx_glow_" + name, file, smooth, VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL,
                RenderPhase.EYES_PROGRAM, RenderPhase.LIGHTNING_TRANSPARENCY, false);
    }

    /** Number of animation frames or separate pictures on the sheet. */
    public int frames() {
        return columns * rows;
    }

    RenderLayer layer(Blend blend) {
        if (blend == Blend.GLOW) {
            return glow;
        }
        return ShaderPacks.inUse() ? bodyInPacks : body;
    }

    float left(int frame) {
        return (float) (frame % columns) / columns;
    }

    float top(int frame) {
        return (float) (frame / columns) / rows;
    }

    float frameWidth() {
        return 1.0F / columns;
    }

    float frameHeight() {
        return 1.0F / rows;
    }

    private static RenderLayer layer(String name, Identifier file, boolean smooth, VertexFormat format,
                                     RenderPhase.ShaderProgram program, RenderPhase.Transparency transparency, boolean sorted) {
        return RenderLayer.of(WizardingCraft.MOD_ID + "_" + name, format, VertexFormat.DrawMode.QUADS, BUFFER_BYTES, false, sorted,
                RenderLayer.MultiPhaseParameters.builder()
                        .program(program)
                        .texture(new RenderPhase.Texture(file, smooth, false))
                        .transparency(transparency)
                        .lightmap(RenderPhase.ENABLE_LIGHTMAP)
                        .cull(RenderPhase.DISABLE_CULLING)
                        .writeMaskState(RenderPhase.COLOR_MASK)
                        .build(false));
    }
}
