package com.wizardingcraft.client.render.block;

import com.wizardingcraft.block.HouseDoorBlock;
import com.wizardingcraft.block.entity.HouseDoorBlockEntity;
import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.MeshPart;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.house.House;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

/** Each House door opens in a way of its own: iron leaves, curling thorns, a parting sky or a drawn curtain of water. */
public final class HouseDoorRenderer implements BlockEntityRenderer<HouseDoorBlockEntity> {
    private static final String[] SIDES = {"left", "right"};
    private static final int VINES = 4;
    private static final int STREAMS = 8;
    private static final float STREAM_WIDTH = 6.0F;
    private static final float WATER_TOP = 1.25F;
    private static final float WATER_BOTTOM = -1.4F;
    /** Bright, because the cellars shine through it. */
    private static final int WATER = 0xF07CCBFF;
    private static final Identifier RUNNING_WATER = Identifier.ofVanilla("block/water_flow");
    private static final float HALF = 24.0F;

    public HouseDoorRenderer(BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(HouseDoorBlockEntity door, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        BlockState state = door.getCachedState();
        World world = door.getWorld();
        if (world == null || !(state.getBlock() instanceof HouseDoorBlock block)) {
            return;
        }
        House house = block.house();
        Mesh mesh = Meshes.get(house.asString() + "_door").rest();
        float open = door.swing(tickDelta);
        float time = world.getTime() % 24_000L + tickDelta;
        switch (house) {
            case KILN -> swingLeaves(mesh, open);
            case BRIAR -> curlVines(mesh, open, time);
            case COMET -> partSky(mesh, open, time);
            case TIDE -> stirFoam(mesh, open, time);
        }
        // The middle of a door is a dark place, so it takes the light of the room before it.
        int inFront = WorldRenderer.getLightmapCoordinates(world, door.getPos().offset(state.get(HouseDoorBlock.FACING)));
        int bright = LightmapTextureManager.pack(Math.max(LightmapTextureManager.getBlockLightCoordinates(light), LightmapTextureManager.getBlockLightCoordinates(inFront)),
                Math.max(LightmapTextureManager.getSkyLightCoordinates(light), LightmapTextureManager.getSkyLightCoordinates(inFront)));
        matrices.push();
        matrices.translate(0.5, 0.5, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - state.get(HouseDoorBlock.FACING).asRotation()));
        mesh.draw(matrices, layers, bright);
        if (house == House.TIDE) {
            pourWater(matrices.peek(), layers.getBuffer(TexturedRenderLayers.getEntityTranslucentCull()), open);
        }
        matrices.pop();
    }

    private static void swingLeaves(Mesh mesh, float open) {
        float angle = Ease.outBack(open) * 1.72F;
        mesh.part("left").turn(0.0F, -angle, 0.0F);
        mesh.part("right").turn(0.0F, angle, 0.0F);
    }

    private static void curlVines(Mesh mesh, float open, float time) {
        for (int side = 0; side < SIDES.length; side++) {
            float sign = side == 0 ? 1.0F : -1.0F;
            for (int row = 0; row < VINES; row++) {
                // One after the other, from the middle outwards.
                float late = Math.abs(row - 1.5F) * 0.14F;
                float share = Ease.smooth(late, 0.72F + late, open);
                float breath = 0.025F * MathHelper.sin(time * 0.06F + row * 1.9F + side);
                float up = row % 2 == 0 ? 0.24F : -0.24F;
                MeshPart vine = mesh.part(SIDES[side] + "_" + row);
                vine.turn(0.0F, 0.0F, sign * (up + breath + Math.signum(up) * 1.3F * share));
                vine.scale = 1.0F - 0.72F * share;
            }
        }
    }

    /** First the rings of the astrolabe find their place, then the sky slides apart into the walls. */
    private static void partSky(Mesh mesh, float open, float time) {
        float unlock = Ease.smooth(0.0F, 0.5F, open);
        float slide = Ease.smooth(0.42F, 1.0F, open);
        mesh.part("outer").turn(0.0F, 0.0F, time * 0.006F + unlock * 3.1F);
        mesh.part("inner").turn(0.0F, 0.0F, -time * 0.011F - unlock * 4.7F);
        mesh.part("star").turn(0.0F, 0.0F, time * 0.02F + unlock * 6.0F);
        float left = 1.0F - Ease.smooth(0.3F, 0.55F, open);
        for (String ring : new String[]{"outer", "inner", "star"}) {
            mesh.part(ring).scale = Math.max(0.001F, left);
            mesh.part(ring).visible = left > 0.01F;
        }
        for (int i = 0; i < 4; i++) {
            float x = i == 1 || i == 2 ? 1.0F : -1.0F;
            float y = i < 2 ? 1.0F : -1.0F;
            mesh.part("panel_" + i).move(x * slide * (HALF - 1.0F), y * slide * (HALF - 1.0F), 0.0F);
        }
    }

    /** How far a stream is drawn aside, in sixteenths of a block. */
    private static float aside(int stream, float open) {
        float side = stream < STREAMS / 2 ? -1.0F : 1.0F;
        float fromMiddle = Math.abs(stream - (STREAMS - 1) * 0.5F);
        return side * (STREAMS * 0.5F - 0.5F - fromMiddle) * STREAM_WIDTH * 0.86F * Ease.smooth(0.0F, 1.0F, open);
    }

    private static void stirFoam(Mesh mesh, float open, float time) {
        for (int i = 0; i < STREAMS; i++) {
            MeshPart foam = mesh.part("foam_" + i);
            foam.move(aside(i, open), 0.9F * MathHelper.sin(time * 0.7F + i * 2.1F), 0.6F * MathHelper.sin(time * 0.45F + i * 1.3F));
            foam.scale = 0.9F + 0.18F * MathHelper.sin(time * 0.55F + i * 2.9F);
        }
    }

    /** The game's own running water, from the pipe down to the trough. */
    private static void pourWater(MatrixStack.Entry place, VertexConsumer out, float open) {
        Sprite water = MinecraftClient.getInstance().getSpriteAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE).apply(RUNNING_WATER);
        for (int i = 0; i < STREAMS; i++) {
            float left = ((i - STREAMS * 0.5F) * STREAM_WIDTH + aside(i, open)) / 16.0F;
            float right = left + STREAM_WIDTH / 16.0F;
            float deep = (i % 2 == 0 ? 2.6F : 1.8F) / 16.0F;
            // Neighbours show neighbouring stripes of the picture, so that it looks like one fall.
            float u0 = water.getFrameU(i % 2 * STREAM_WIDTH / 32.0F);
            float u1 = water.getFrameU((i % 2 + 1) * STREAM_WIDTH / 32.0F);
            for (float top = WATER_TOP; top > WATER_BOTTOM; top -= 1.0F) {
                float bottom = Math.max(WATER_BOTTOM, top - 1.0F);
                float v0 = water.getFrameV(0.0F);
                float v1 = water.getFrameV((top - bottom) * 0.5F);
                stripe(place, out, left, right, top, bottom, -deep, u0, u1, v0, v1);
                stripe(place, out, right, left, top, bottom, deep, u0, u1, v0, v1);
            }
        }
    }

    private static void stripe(MatrixStack.Entry place, VertexConsumer out, float x0, float x1, float top, float bottom, float z,
                               float u0, float u1, float v0, float v1) {
        float front = Math.signum(z);
        // Seen from the front, x0 is on the right.
        out.vertex(place, x0, bottom, z).color(WATER).texture(u0, v1).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(place, 0.0F, 0.0F, front);
        out.vertex(place, x0, top, z).color(WATER).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(place, 0.0F, 0.0F, front);
        out.vertex(place, x1, top, z).color(WATER).texture(u1, v0).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(place, 0.0F, 0.0F, front);
        out.vertex(place, x1, bottom, z).color(WATER).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(place, 0.0F, 0.0F, front);
    }

    @Override
    public boolean rendersOutsideBoundingBox(HouseDoorBlockEntity door) {
        return true;
    }
}
