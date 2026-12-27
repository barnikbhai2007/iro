package com.wizardingcraft.client.render.block;

import com.wizardingcraft.block.entity.ClockworkStairBlockEntity;
import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.clockwork.StairMotion;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** The three flights of the Clockwork Stair, and the railings that let people through only where a flight ends. */
public final class ClockworkStairRenderer implements BlockEntityRenderer<ClockworkStairBlockEntity> {
    private static final int LAMP = 0xFFE9A0;
    private static final int SEA = 0x4AE3CC;
    /** How far a piece of railing sinks into the floor to let people through. */
    private static final float SINKS = 1.05F;
    private static final double GALLERY_RAIL = 9.55;
    private static final double LANDING_RAIL = 3.3;

    public ClockworkStairRenderer(BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(ClockworkStairBlockEntity stair, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        World world = stair.getWorld();
        if (world == null) {
            return;
        }
        double[] bearings = new double[StairMotion.FLIGHTS];
        for (int flight = 0; flight < StairMotion.FLIGHTS; flight++) {
            bearings[flight] = stair.bearing(flight, tickDelta);
        }
        matrices.push();
        matrices.translate(0.5, 0.0, 0.5);
        for (int flight = 0; flight < StairMotion.FLIGHTS; flight++) {
            Mesh mesh = Meshes.get(StairMotion.climbsOutwards(flight) ? "flight_outwards" : "flight_inwards").rest();
            // The lowest one stands on the floor and hides its cogwheel in it.
            mesh.part("gear").visible = flight > 0;
            matrices.push();
            matrices.translate(0.0, flight * StairMotion.RISE, 0.0);
            matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees((float) bearings[flight]));
            mesh.draw(matrices, layers, lightAt(world, stair, bearings[flight], 6.5, (flight + 0.5) * StairMotion.RISE + 1.0));
            matrices.pop();
        }
        for (int level = 1; level <= StairMotion.FLIGHTS; level++) {
            fence(stair, world, matrices, layers, level, level % 2 == 0 ? LANDING_RAIL : GALLERY_RAIL, tickDelta);
        }
        matrices.pop();
        FxStage.sketch(stair, canvas -> glow(canvas, stair));
    }

    private static int lightAt(World world, ClockworkStairBlockEntity stair, double bearing, double out, double up) {
        double angle = Math.toRadians(bearing);
        Vec3d foot = stair.foot();
        return WorldRenderer.getLightmapCoordinates(world, BlockPos.ofFloored(foot.x + out * Math.sin(angle), foot.y + up, foot.z - out * Math.cos(angle)));
    }

    /** A closed ring of railing around the shaft or along a gallery. */
    private static void fence(ClockworkStairBlockEntity stair, World world, MatrixStack matrices, VertexConsumerProvider layers,
                              int level, double radius, float tickDelta) {
        Mesh rail = Meshes.get("stair_rail").rest();
        int pieces = MathHelper.ceil(2.0 * Math.PI * radius);
        double height = level * StairMotion.RISE;
        for (int i = 0; i < pieces; i++) {
            double bearing = 360.0 * i / pieces;
            float sunk = stair.gap(level, bearing, radius, tickDelta) * SINKS;
            if (sunk >= SINKS) {
                continue;
            }
            matrices.push();
            matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees((float) bearing));
            matrices.translate(0.0, height - sunk, -radius);
            rail.draw(matrices, layers, lightAt(world, stair, bearing, radius, height + 0.5));
            matrices.pop();
        }
    }

    /** Light climbs through the glass of the shaft. */
    private static void glow(FxCanvas canvas, ClockworkStairBlockEntity stair) {
        Vec3d foot = stair.foot();
        float pulse = 0.85F + 0.15F * MathHelper.sin(canvas.time() * 0.08F);
        double top = StairMotion.FLIGHTS * StairMotion.RISE + 6.0;
        canvas.ribbon(FxTexture.BEAM, Blend.GLOW, new Vec3d[]{foot.add(0.0, 1.0, 0.0), foot.add(0.0, top * 0.5, 0.0), foot.add(0.0, top, 0.0)}, 2.6F, Taper.ENDS,
                SEA, LAMP, 0.2F * pulse, canvas.time() * -0.02F, 6.0F);
        for (int level = 0; level < 4; level++) {
            double climbs = (canvas.time() * 0.035 + level * top / 4.0) % top;
            float fade = (float) MathHelper.clamp(Math.min(climbs, top - climbs) / 3.0, 0.0, 1.0);
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, foot.add(0.0, climbs, 0.0), 2.4, 0.0, LAMP, 0.3F * fade);
        }
    }

    @Override
    public boolean rendersOutsideBoundingBox(ClockworkStairBlockEntity stair) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 96;
    }
}
