package com.wizardingcraft.client.render.block;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.block.HouseBannerBlock;
import com.wizardingcraft.block.entity.HouseBannerBlockEntity;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.house.House;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;
import org.joml.Vector3f;

/** Draws a House banner: a brass rail, and cloth that stirs indoors and billows under the open sky. */
public final class HouseBannerRenderer implements BlockEntityRenderer<HouseBannerBlockEntity> {
    private static final int WHITE = 0xFFFFFFFF;
    private static final double RAIL_HEIGHT = 12.0 / 16.0;
    private static final double RAIL_FROM_MIDDLE = 3.4 / 16.0;
    private static final float WIDTH = 24.0F / 16.0F;
    private static final float LENGTH = 52.0F / 16.0F;
    private static final int COLUMNS = 8;
    private static final int ROWS = 16;

    /** Corner points of the cloth, reused for every banner. */
    private final Vector3f[][] cloth = new Vector3f[ROWS + 1][COLUMNS + 1];

    public HouseBannerRenderer(BlockEntityRendererFactory.Context context) {
        for (Vector3f[] row : cloth) {
            for (int column = 0; column <= COLUMNS; column++) {
                row[column] = new Vector3f();
            }
        }
    }

    @Override
    public void render(HouseBannerBlockEntity banner, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        World world = banner.getWorld();
        if (world == null || !(banner.getCachedState().getBlock() instanceof HouseBannerBlock block)) {
            return;
        }
        House house = block.house();
        matrices.push();
        matrices.translate(0.5, RAIL_HEIGHT, 0.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - banner.getCachedState().get(HouseBannerBlock.FACING).asRotation()));
        matrices.translate(0.0, 0.0, RAIL_FROM_MIDDLE);
        Meshes.get(house.asString() + "_banner_pole").rest().draw(matrices, layers, light);
        float wind = 0.35F + 0.65F * LightmapTextureManager.getSkyLightCoordinates(light) / 15.0F + 0.8F * world.getRainGradient(tickDelta);
        hang(world.getTime() + tickDelta, phase(banner.getPos()), wind);
        draw(matrices.peek(), layers.getBuffer(RenderLayer.getEntityCutoutNoCull(texture(house))), light);
        matrices.pop();
    }

    private static Identifier texture(House house) {
        return WizardingCraft.id("textures/entity/" + house.asString() + "_banner.png");
    }

    private static double phase(BlockPos pos) {
        return (pos.getX() * 0.7 + pos.getZ() * 0.9 + pos.getY() * 0.3) % (Math.PI * 2.0);
    }

    /** Waves run down the cloth and grow towards its free end. It never swings into the wall behind it. */
    private void hang(double time, double phase, float wind) {
        for (int row = 0; row <= ROWS; row++) {
            double down = (double) row / ROWS;
            double loose = Math.pow(down, 1.35) * wind;
            for (int column = 0; column <= COLUMNS; column++) {
                double across = (double) column / COLUMNS - 0.5;
                double wave = Math.sin(time * 0.062 - down * 4.6 + across * 1.3 + phase) * 0.62
                        + Math.sin(time * 0.107 - down * 8.0 - across * 2.4 + phase * 2.0) * 0.24;
                double fold = Math.sin(across * Math.PI * 8.0 + 0.6) * 0.018 * Math.min(1.0, 0.35 + down);
                double forward = loose * 0.13 * (1.0 + wave) + fold + 0.02;
                double shorter = loose * 0.05 * (1.0 + wave);
                cloth[row][column].set((float) (across * WIDTH), (float) (-down * LENGTH + shorter * down), (float) -forward);
            }
        }
    }

    private void draw(MatrixStack.Entry entry, VertexConsumer out, int light) {
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                corner(entry, out, row, column, light);
                corner(entry, out, row, column + 1, light);
                corner(entry, out, row + 1, column + 1, light);
                corner(entry, out, row + 1, column, light);
            }
        }
    }

    private void corner(MatrixStack.Entry entry, VertexConsumer out, int row, int column, int light) {
        Vector3f right = new Vector3f(cloth[row][Math.min(column + 1, COLUMNS)]).sub(cloth[row][Math.max(column - 1, 0)]);
        Vector3f down = new Vector3f(cloth[Math.min(row + 1, ROWS)][column]).sub(cloth[Math.max(row - 1, 0)][column]);
        Vector3f normal = right.cross(down).normalize();
        Vector3f point = cloth[row][column];
        // Seen from the front, the picture's left edge is on the side of positive x.
        out.vertex(entry, point.x, point.y, point.z).color(WHITE)
                .texture(1.0F - (float) column / COLUMNS, MathHelper.clamp((float) row / ROWS, 0.0F, 1.0F))
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, normal.x, normal.y, normal.z);
    }

    @Override
    public boolean rendersOutsideBoundingBox(HouseBannerBlockEntity banner) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 128;
    }
}
