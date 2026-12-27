package com.wizardingcraft.client.render.model;

import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;

import java.util.function.Supplier;

/** Spreads one large moving picture over four by four blocks, so a tideglass vault shows a single sky. */
public final class TideglassModel extends ForwardingBakedModel {
    private static final int BLOCKS = 4;
    private static final int WHITE = 0xFFFFFFFF;

    private final RenderMaterial glow;

    TideglassModel(BakedModel model, Renderer renderer) {
        this.wrapped = model;
        this.glow = renderer.materialFinder().ambientOcclusion(TriState.FALSE).disableDiffuse(true).emissive(true).find();
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockRenderView world, BlockState state, BlockPos pos, Supplier<Random> random, RenderContext context) {
        for (Direction side : Direction.values()) {
            face(context.getEmitter(), side, column(side, pos), row(side, pos));
        }
    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<Random> random, RenderContext context) {
        for (Direction side : Direction.values()) {
            face(context.getEmitter(), side, side.getAxis().ordinal(), 1);
        }
    }

    /** Which way the picture runs to the right, seen from outside. */
    private static int column(Direction side, BlockPos pos) {
        return switch (side) {
            case UP, DOWN, SOUTH -> pos.getX();
            case NORTH -> -pos.getX() - 1;
            case WEST -> pos.getZ();
            case EAST -> -pos.getZ() - 1;
        };
    }

    /** Which way the picture runs downwards. */
    private static int row(Direction side, BlockPos pos) {
        return switch (side) {
            case UP -> pos.getZ();
            case DOWN -> -pos.getZ() - 1;
            default -> -pos.getY() - 1;
        };
    }

    private void face(QuadEmitter emitter, Direction side, int column, int row) {
        float u0 = (float) Math.floorMod(column, BLOCKS) / BLOCKS;
        float v0 = (float) Math.floorMod(row, BLOCKS) / BLOCKS;
        float u1 = u0 + 1.0F / BLOCKS;
        float v1 = v0 + 1.0F / BLOCKS;
        emitter.square(side, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F)
                .uv(0, u0, v0).uv(1, u0, v1).uv(2, u1, v1).uv(3, u1, v0)
                .spriteBake(wrapped.getParticleSprite(), MutableQuadView.BAKE_NORMALIZED)
                .color(WHITE, WHITE, WHITE, WHITE)
                .material(glow)
                .emit();
    }
}
