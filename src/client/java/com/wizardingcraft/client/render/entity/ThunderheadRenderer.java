package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.entity.galeball.ThunderheadEntity;
import com.wizardingcraft.entity.galeball.ThunderheadEntity.Mood;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Draws a Thunderhead. It puffs as it drifts, swells and shakes before it strikes, and stretches when it does. */
public final class ThunderheadRenderer extends EntityRenderer<ThunderheadEntity> {
    private static final String SHAPE = "thunderhead";
    private static final float SIZE = 0.88F;
    private static final float SWELLS = 0.3F;
    private static final float SHAKES = 0.09F;
    private static final float STRETCHES = 0.34F;
    private static final float TUMBLES = 0.62F;
    private static final int WHITE = 0xFFFFFF;

    public ThunderheadRenderer(EntityRendererFactory.Context context) {
        super(context);
        shadowRadius = 0.6F;
    }

    @Override
    public void render(ThunderheadEntity storm, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        float time = storm.age + tickDelta;
        float since = Math.max(0.0F, storm.moodTicks() - 1.0F + tickDelta);
        Mood mood = storm.mood();
        float anger = mood == Mood.RUMBLES ? Ease.clamp(since / ThunderheadEntity.RUMBLE_TICKS) : 0.0F;
        float rush = mood == Mood.LUNGES || mood == Mood.BATTED ? Ease.clamp(since / 3.0F) : 0.0F;

        matrices.push();
        matrices.translate(0.0F, storm.getHeight() / 2.0F, 0.0F);
        matrices.translate(shake(time, 5.3F) * anger, shake(time, 6.1F) * anger, shake(time, 4.7F) * anger);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-storm.getPitch(tickDelta)));
        if (mood == Mood.BATTED) {
            // Hit so hard that it tumbles head over heels.
            matrices.multiply(RotationAxis.POSITIVE_X.rotation(-since * TUMBLES));
        }
        float size = SIZE * (1.0F + SWELLS * anger * anger);
        float thin = mood == Mood.LUNGES ? 1.0F - STRETCHES * 0.5F * rush : 1.0F;
        float along = mood == Mood.LUNGES ? 1.0F + STRETCHES * rush : 1.0F;
        matrices.scale(size * thin, size * thin, size * along);

        // It flashes white, faster and faster, like anything else in this world that is about to go off.
        float flash = anger > 0.0F && MathHelper.sin(since * since * 0.16F) > 0.3F ? 0.55F * anger : 0.0F;
        int overlay = OverlayTexture.packUv(OverlayTexture.getU(flash), OverlayTexture.getV(false));
        int color = mood == Mood.BATTED ? Ease.mix(WHITE, storm.color(), 0.6F) : WHITE;
        pose(time, mood, anger).draw(matrices, layers, light, overlay, 0xFF000000 | color);
        matrices.pop();
        super.render(storm, yaw, tickDelta, matrices, layers, light);
    }

    private static float shake(float time, float speed) {
        return MathHelper.sin(time * speed) * SHAKES;
    }

    private static Mesh pose(float time, Mood mood, float anger) {
        Mesh mesh = Meshes.get(SHAPE).rest();
        float breath = 0.05F + 0.1F * anger;
        mesh.part("puff_left").scale = 1.0F + breath * MathHelper.sin(time * 0.17F);
        mesh.part("puff_right").scale = 1.0F + breath * MathHelper.sin(time * 0.15F + 2.1F);
        mesh.part("puff_top").scale = 1.0F + breath * MathHelper.sin(time * 0.13F + 4.2F);
        mesh.part("puff_back").scale = 1.0F + breath * MathHelper.sin(time * 0.19F + 1.3F);
        boolean isAngry = mood == Mood.RUMBLES || mood == Mood.LUNGES;
        // At rest it only looks grumpy.
        mesh.part("brows").move(0.0F, isAngry ? -0.5F * Math.max(anger, 0.7F) : 0.9F, 0.0F);
        mesh.part("eyes").scale = isAngry ? 1.12F : 1.0F;
        mesh.part("mouth").scale = isAngry ? 1.5F : 1.0F;
        // Lightning comes and goes, and stays while it is angry.
        int beat = MathHelper.floor(time / 3.0F);
        mesh.part("bolt_1").visible = isAngry || Math.floorMod(beat * 7, 11) < 4;
        mesh.part("bolt_2").visible = isAngry || Math.floorMod(beat * 5, 13) < 4;
        mesh.part("bolt_1").turn(0.0F, beat * 1.3F, 0.0F);
        mesh.part("bolt_2").turn(0.0F, beat * 2.1F, 0.0F);
        return mesh;
    }

    @Override
    public Identifier getTexture(ThunderheadEntity storm) {
        return Meshes.get(SHAPE).texture();
    }
}
