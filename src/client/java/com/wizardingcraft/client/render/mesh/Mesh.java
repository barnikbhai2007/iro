package com.wizardingcraft.client.render.mesh;

import com.wizardingcraft.client.render.mesh.MeshPart.Surface;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * A shape made by tools/assetgen for things that move, or that are too big for a block model. It is a
 * tree of parts, one unit is a sixteenth of a block, up is up, and its front looks north.
 */
public final class Mesh {
    private static final int WHITE = 0xFFFFFFFF;

    private final Identifier texture;
    private final MeshPart root;
    private final Map<String, MeshPart> parts = new HashMap<>();
    private final boolean glows;
    private final boolean clear;

    Mesh(Identifier texture, MeshPart root) {
        this.texture = texture;
        this.root = root;
        root.forEach(part -> parts.put(part.name, part));
        this.glows = root.has(Surface.GLOW);
        this.clear = root.has(Surface.GLASS);
    }

    public MeshPart part(String name) {
        MeshPart part = parts.get(name);
        if (part == null) {
            throw new IllegalArgumentException("There is no part called " + name + " in " + texture);
        }
        return part;
    }

    /** Every part back to its resting pose. Meshes are shared, so call this before posing one. */
    public Mesh rest() {
        root.reset();
        return this;
    }

    public void draw(MatrixStack matrices, VertexConsumerProvider layers, int light) {
        draw(matrices, layers, light, OverlayTexture.DEFAULT_UV, WHITE);
    }

    /** @param color multiplies the texture, as ARGB */
    public void draw(MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay, int color) {
        VertexConsumer solid = layers.getBuffer(RenderLayer.getEntityCutoutNoCull(texture));
        root.draw(matrices, solid, Surface.SOLID, light, overlay, color);
        if (glows) {
            root.draw(matrices, solid, Surface.GLOW, light, overlay, color);
            // Once more in a layer that shader packs know to be a light source, so that they add bloom.
            root.draw(matrices, layers.getBuffer(RenderLayer.getEntityTranslucentEmissive(texture)), Surface.GLOW, light, overlay, color);
        }
        if (clear) {
            root.draw(matrices, layers.getBuffer(RenderLayer.getEntityTranslucentCull(texture)), Surface.GLASS, light, overlay, color);
        }
    }

    /** Draws all of it in a single layer, for ghosts and other things made of light. */
    public void draw(MatrixStack matrices, VertexConsumer out, int light, int overlay, int color) {
        for (Surface surface : Surface.values()) {
            root.draw(matrices, out, surface, light, overlay, color);
        }
    }

    public Identifier texture() {
        return texture;
    }
}
