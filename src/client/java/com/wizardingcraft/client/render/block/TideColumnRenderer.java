package com.wizardingcraft.client.render.block;

import com.wizardingcraft.block.ColumnPart;
import com.wizardingcraft.block.TideColumnBlock;
import com.wizardingcraft.block.entity.TideColumnBlockEntity;
import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.state.ClientWizardState;
import com.wizardingcraft.house.House;
import net.minecraft.block.BlockState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

/** The water in a Tide-Column, which stands higher the more points its House has, and the number on its foot. */
public final class TideColumnRenderer implements BlockEntityRenderer<TideColumnBlockEntity> {
    /** Inside the glass, from the floor of the lowest block. */
    private static final float FOOT = 5.0F / 16.0F;
    private static final float HEAD = 5.0F / 16.0F;
    private static final int TALLEST = 32;
    /** So much fills a column that stands alone. */
    private static final int LEAST_SCALE = 100;
    private static final float TEXT_SIZE = 1.0F / 52.0F;

    private final TextRenderer text;

    public TideColumnRenderer(BlockEntityRendererFactory.Context context) {
        text = context.getTextRenderer();
    }

    @Override
    public void render(TideColumnBlockEntity column, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        BlockState state = column.getCachedState();
        World world = column.getWorld();
        if (world == null || !(state.getBlock() instanceof TideColumnBlock block) || state.get(TideColumnBlock.PART) != ColumnPart.LOWER) {
            return;
        }
        House house = block.house();
        int points = ClientWizardState.housePoints(house);
        int most = LEAST_SCALE;
        for (House other : House.values()) {
            most = Math.max(most, ClientWizardState.housePoints(other));
        }
        float room = heightOf(world, column.getPos(), state) - FOOT - HEAD;
        float time = world.getTime() % 24_000L + tickDelta;
        // Even a House without points has a puddle. The leading one never quite reaches the top.
        float level = MathHelper.clamp(0.05F + 0.87F * points / most, 0.05F, 0.95F) * room + 0.012F * MathHelper.sin(time * 0.09F + house.ordinal() * 1.7F);

        Mesh water = Meshes.get("tide_water").rest();
        water.part("water").dye = 0xFF000000 | house.baseColor();
        water.part("surface").dye = 0xFF000000 | house.lightColor();
        matrices.push();
        matrices.translate(0.5, FOOT, 0.5);
        matrices.push();
        matrices.scale(1.0F, level, 1.0F);
        water.part("surface").visible = false;
        water.draw(matrices, layers, LightmapTextureManager.MAX_LIGHT_COORDINATE);
        matrices.pop();
        matrices.translate(0.0, level, 0.0);
        water.part("surface").visible = true;
        water.part("water").visible = false;
        water.draw(matrices, layers, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, 0xFFFFFFFF);
        matrices.pop();

        for (int side = 0; side < 4; side++) {
            matrices.push();
            matrices.translate(0.5, 3.0 / 16.0, 0.5);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 90.0F));
            matrices.translate(0.0, 0.0, 6.5 / 16.0 + 0.006);
            matrices.scale(TEXT_SIZE, -TEXT_SIZE, TEXT_SIZE);
            String number = Integer.toString(points);
            text.draw(number, -text.getWidth(number) / 2.0F + 0.5F, -4.0F, 0xFF000000 | 0xFFFFFF, false, matrices.peek().getPositionMatrix(), layers,
                    TextRenderer.TextLayerType.POLYGON_OFFSET, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
            matrices.pop();
        }
    }

    private static int heightOf(World world, BlockPos foot, BlockState state) {
        int height = 1;
        while (height < TALLEST && world.getBlockState(foot.up(height)).isOf(state.getBlock())) {
            height++;
        }
        return height;
    }

    @Override
    public boolean rendersOutsideBoundingBox(TideColumnBlockEntity column) {
        return true;
    }
}
