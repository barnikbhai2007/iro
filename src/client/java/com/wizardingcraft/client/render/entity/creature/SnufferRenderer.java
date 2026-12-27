package com.wizardingcraft.client.render.entity.creature;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.entity.creature.SnufferEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/** The bell swings like one that somebody carries, and the ribbons of smoke under it lag behind. */
public final class SnufferRenderer extends CreatureRenderer<SnufferEntity> {
    private static final int RIBBONS = 6;
    private static final float MOST_DRAG = 0.9F;

    public SnufferRenderer(EntityRendererFactory.Context context) {
        super(context, "snuffer", 1.0F, 0.0F);
    }

    @Override
    protected void pose(Mesh mesh, SnufferEntity snuffer, float tickDelta, float time, float headYaw, float headPitch) {
        float phase = time + snuffer.getId() * 13.0F;
        float fed = snuffer.fed(tickDelta);
        float turn = (180.0F - MathHelper.lerpAngleDegrees(tickDelta, snuffer.prevBodyYaw, snuffer.bodyYaw)) * DEGREE;
        float goneX = (float) (snuffer.getX() - snuffer.prevX);
        float goneZ = (float) (snuffer.getZ() - snuffer.prevZ);
        float aside = goneX * cos(turn) - goneZ * sin(turn);
        float ahead = goneX * sin(turn) + goneZ * cos(turn);

        // The mouth of the bell points at whoever it is after.
        float tilt = 0.42F + 0.07F * sin(phase * 0.09F) + 0.3F * fed + 0.35F * MathHelper.clamp(headPitch, -0.6F, 0.6F);
        mesh.part("bell").turn(tilt, headYaw * 0.8F, 0.1F * sin(phase * 0.067F) - aside * 0.8F);
        mesh.part("bell").move(0.0F, 1.2F * sin(phase * 0.08F), 0.0F);
        mesh.part("handle_end").turn(0.16F * sin(phase * 0.11F), 0.2F * sin(phase * 0.07F), 0.0F);
        mesh.part("light").scale = 0.86F + 0.12F * sin(phase * 0.9F) * sin(phase * 0.37F) + 0.75F * fed;
        for (int k = 0; k < RIBBONS; k++) {
            float wave = phase * 0.13F + k * 1.05F;
            float back = MathHelper.clamp(ahead * 2.6F, -MOST_DRAG, MOST_DRAG);
            float side = MathHelper.clamp(aside * -2.6F, -MOST_DRAG, MOST_DRAG);
            mesh.part("ribbon" + k + "a").turn(-tilt * 0.8F + back * 0.5F + 0.12F * sin(wave), 0.0F, side * 0.5F + 0.1F * cos(wave * 0.8F));
            mesh.part("ribbon" + k + "b").turn(back * 0.35F + 0.22F * sin(wave - 0.9F), 0.0F, side * 0.35F + 0.18F * cos(wave * 0.8F - 0.9F));
            mesh.part("ribbon" + k + "c").turn(back * 0.35F + 0.34F * sin(wave - 1.8F), 0.0F, side * 0.35F + 0.28F * cos(wave * 0.8F - 1.8F));
        }
    }

    /** It does not fall over but shrinks into its own bell. */
    @Override
    protected void place(MatrixStack matrices, SnufferEntity snuffer, float tickDelta, float time) {
        if (snuffer.deathTime > 0) {
            float left = 1.0F - Math.min(1.0F, (snuffer.deathTime + tickDelta) / 20.0F);
            matrices.translate(0.0F, 1.5F * (1.0F - left), 0.0F);
            matrices.scale(left, 1.0F + (1.0F - left) * 0.6F, left);
        }
    }
}
