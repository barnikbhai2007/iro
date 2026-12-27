package com.wizardingcraft.client.vfx.engine;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/** Chunks of the ground thrown up by a blast. They are only for show: no block is ever broken. */
public final class Debris {
    private static final int MAX_CHUNKS = 200;
    private static final double GRAVITY = 0.045;
    private static final double DRAG = 0.985;
    private static final int SHRINK_TICKS = 10;

    private static final List<Debris> CHUNKS = new ArrayList<>();

    private final BlockState state;
    private final float size;
    private final int life;
    private final float spinX;
    private final float spinY;
    private Vec3d previous;
    private Vec3d pos;
    private Vec3d velocity;
    private float turn;
    private float previousTurn;
    private int age;

    private Debris(BlockState state, Vec3d pos, Vec3d velocity, float size) {
        this.state = state;
        this.pos = pos;
        this.previous = pos;
        this.velocity = velocity;
        this.size = size;
        this.life = 36 + FxStage.random().nextInt(28);
        this.spinX = 0.6F + FxStage.random().nextFloat();
        this.spinY = 0.6F + FxStage.random().nextFloat();
    }

    public static void fling(BlockState state, Vec3d pos, Vec3d velocity, float size) {
        if (state.getRenderType() == BlockRenderType.MODEL && CHUNKS.size() < MAX_CHUNKS) {
            CHUNKS.add(new Debris(state, pos, velocity, size));
        }
    }

    static void tick(ClientWorld world) {
        CHUNKS.removeIf(chunk -> !chunk.move(world));
    }

    static void clear() {
        CHUNKS.clear();
    }

    private boolean move(ClientWorld world) {
        previous = pos;
        previousTurn = turn;
        velocity = velocity.multiply(DRAG).add(0.0, -GRAVITY, 0.0);
        Vec3d next = pos.add(velocity);
        double floor = floorAt(world, next);
        if (velocity.y < 0.0 && next.y - size * 0.5 < floor) {
            next = new Vec3d(next.x, floor + size * 0.5, next.z);
            velocity = new Vec3d(velocity.x * 0.55, velocity.y * -0.32, velocity.z * 0.55);
        }
        turn += (float) velocity.length() * 55.0F;
        pos = next;
        if (age % 3 == 0 && age < 18 && velocity.lengthSquared() > 0.03) {
            FxParticle.Look.smoke(0x9A948C).size(size * 0.5, size * 1.6).alpha(0.35F).life(12, 20).spawn(pos, velocity.multiply(0.15));
        }
        return ++age < life;
    }

    private static double floorAt(ClientWorld world, Vec3d point) {
        BlockPos block = BlockPos.ofFloored(point);
        VoxelShape shape = world.getBlockState(block).getCollisionShape(world, block);
        return shape.isEmpty() ? Double.NEGATIVE_INFINITY : block.getY() + shape.getMax(Direction.Axis.Y);
    }

    public static void render(WorldRenderContext context) {
        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();
        if (CHUNKS.isEmpty() || matrices == null || consumers == null) {
            return;
        }
        float tickDelta = context.tickCounter().getTickDelta(false);
        Vec3d eye = context.camera().getPos();
        for (Debris chunk : CHUNKS) {
            Vec3d at = chunk.previous.lerp(chunk.pos, tickDelta);
            float left = chunk.life - chunk.age - tickDelta;
            float scale = chunk.size * Ease.clamp(left / SHRINK_TICKS);
            float turned = MathHelper.lerp(tickDelta, chunk.previousTurn, chunk.turn);
            matrices.push();
            matrices.translate(at.x - eye.x, at.y - eye.y, at.z - eye.z);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(turned * chunk.spinX));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(turned * chunk.spinY));
            matrices.scale(scale, scale, scale);
            matrices.translate(-0.5F, -0.5F, -0.5F);
            int light = WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(at.add(0.0, 0.3, 0.0)));
            MinecraftClient.getInstance().getBlockRenderManager()
                    .renderBlockAsEntity(chunk.state, matrices, consumers, light, OverlayTexture.DEFAULT_UV);
            matrices.pop();
        }
    }
}
