package com.wizardingcraft.client.render.entity.creature;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Draws creatures from our own meshes, with what the game does for its own: the red flash, and falling over in the end. */
abstract class CreatureRenderer<T extends LivingEntity> extends EntityRenderer<T> {
    protected static final float DEGREE = MathHelper.RADIANS_PER_DEGREE;
    private static final int WHITE = 0xFFFFFFFF;
    private static final float FALL_TICKS = 16.0F;

    private final String shape;
    private final float size;

    CreatureRenderer(EntityRendererFactory.Context context, String shape, float size, float shadow) {
        super(context);
        this.shape = shape;
        this.size = size;
        shadowRadius = shadow;
    }

    /**
     * Puts all parts where they belong.
     *
     * @param headYaw   how far the head is turned, in radians, ready to be given to a part
     * @param headPitch the same for looking up
     */
    protected abstract void pose(Mesh mesh, T creature, float tickDelta, float time, float headYaw, float headPitch);

    /** Moves or turns the whole creature, before anything is drawn. */
    protected void place(MatrixStack matrices, T creature, float tickDelta, float time) {
        if (creature.deathTime > 0) {
            float fallen = MathHelper.sqrt(Math.min(1.0F, (creature.deathTime + tickDelta - 1.0F) / FALL_TICKS));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(fallen * 90.0F));
        }
    }

    /** Things that hang on it and are not part of its mesh. */
    protected void adorn(Mesh mesh, T creature, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
    }

    protected static float sin(float value) {
        return MathHelper.sin(value);
    }

    protected static float cos(float value) {
        return MathHelper.cos(value);
    }

    @Override
    public void render(T creature, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        if (!creature.isInvisible()) {
            float time = creature.age + tickDelta;
            float body = MathHelper.lerpAngleDegrees(tickDelta, creature.prevBodyYaw, creature.bodyYaw);
            float head = MathHelper.wrapDegrees(MathHelper.lerpAngleDegrees(tickDelta, creature.prevHeadYaw, creature.headYaw) - body);
            Mesh mesh = Meshes.get(shape).rest();
            pose(mesh, creature, tickDelta, time, -head * DEGREE, -creature.getPitch(tickDelta) * DEGREE);
            matrices.push();
            float scale = size * creature.getScale() * creature.getScaleFactor();
            matrices.scale(scale, scale, scale);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - body));
            place(matrices, creature, tickDelta, time);
            int overlay = OverlayTexture.packUv(OverlayTexture.getU(0.0F), OverlayTexture.getV(creature.hurtTime > 0 || creature.deathTime > 0));
            mesh.draw(matrices, layers, light, overlay, WHITE);
            adorn(mesh, creature, tickDelta, matrices, layers, light);
            matrices.pop();
        }
        super.render(creature, yaw, tickDelta, matrices, layers, light);
    }

    @Override
    public Identifier getTexture(T creature) {
        return Meshes.get(shape).texture();
    }
}
