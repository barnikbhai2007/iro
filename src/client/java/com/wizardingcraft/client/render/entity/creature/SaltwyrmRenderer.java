package com.wizardingcraft.client.render.entity.creature;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.entity.creature.SaltwyrmEntity.Mood;
import com.wizardingcraft.entity.creature.SaltwyrmEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** The head and all the pieces behind it, each of them turned towards the one in front. */
public final class SaltwyrmRenderer extends EntityRenderer<SaltwyrmEntity> {
    private static final int WHITE = 0xFFFFFFFF;
    private static final int AMBER = 0xFFB53A;
    private static final int PALE = 0xFFF1C4;
    /** How much of the height of the head the first pieces of the neck share. */
    private static final double[] NECK = {0.68, 0.27, 0.05};
    private static final float SMALLEST = 0.56F;
    private static final float HALF_PIECE = 9.0F / 16.0F;

    public SaltwyrmRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public void render(SaltwyrmEntity wyrm, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers, int light) {
        float time = wyrm.age + tickDelta;
        Vec3d feet = wyrm.getLerpedPos(tickDelta);
        double rise = wyrm.rise(tickDelta);
        float turn = MathHelper.lerpAngleDegrees(tickDelta, wyrm.prevYaw, wyrm.getYaw());
        Vec3d ahead = Vec3d.fromPolar(0.0F, turn);
        int left = SaltwyrmEntity.PIECES - wyrm.crumbled(tickDelta);
        // It goes pale before it falls apart.
        float pale = wyrm.isDead() ? MathHelper.clamp((wyrm.deathTime + tickDelta) / 30.0F, 0.0F, 0.6F) : 0.0F;
        int overlay = OverlayTexture.packUv(OverlayTexture.getU(pale), OverlayTexture.getV(wyrm.hurtTime > 0 && !wyrm.isDead()));

        Vec3d neck = feet.add(0.0, rise, 0.0).subtract(ahead.multiply(0.55));
        Vec3d front = neck;
        for (int i = 0; i < left; i++) {
            Vec3d piece = wyrm.piece(i, tickDelta).add(0.0, i < NECK.length ? rise * NECK[i] : 0.0, 0.0);
            float size = MathHelper.lerp(MathHelper.square(i / (SaltwyrmEntity.PIECES - 1.0F)), 1.0F, SMALLEST);
            boolean last = i == SaltwyrmEntity.PIECES - 1;
            Mesh mesh = Meshes.get(last ? "saltwyrm_tail" : "saltwyrm_segment").rest();
            float wave = sin(time * 0.17F - i * 0.7F);
            if (last) {
                mesh.part("club").turn(0.12F * sin(time * 0.2F), 0.35F * wave, 0.0F);
            } else {
                mesh.part("right_fin").turn(0.0F, 0.14F * wave, 0.12F + 0.14F * wave);
                mesh.part("left_fin").turn(0.0F, -0.14F * wave, -0.12F + 0.14F * wave);
            }
            drawPiece(mesh, piece, front, feet, size, matrices, layers, lightAt(wyrm, piece), overlay);
            front = piece;
        }
        drawHead(wyrm, tickDelta, time, turn, rise, matrices, layers, lightAt(wyrm, feet.add(0.0, rise, 0.0)), overlay);
        super.render(wyrm, yaw, tickDelta, matrices, layers, light);
    }

    private static float sin(float value) {
        return MathHelper.sin(value);
    }

    private static int lightAt(SaltwyrmEntity wyrm, Vec3d place) {
        return WorldRenderer.getLightmapCoordinates(wyrm.getWorld(), BlockPos.ofFloored(place.x, place.y + 0.6, place.z));
    }

    private static void drawPiece(Mesh mesh, Vec3d piece, Vec3d front, Vec3d feet, float size, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        Vec3d way = front.subtract(piece);
        matrices.push();
        matrices.translate(piece.x - feet.x, piece.y - feet.y + HALF_PIECE * size, piece.z - feet.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) MathHelper.atan2(-way.x, -way.z)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation((float) MathHelper.atan2(way.y, way.horizontalLength())));
        matrices.scale(size, size, 1.0F);
        matrices.translate(0.0F, -HALF_PIECE, 0.0F);
        mesh.draw(matrices, layers, light, overlay, WHITE);
        matrices.pop();
    }

    private static void drawHead(SaltwyrmEntity wyrm, float tickDelta, float time, float turn, double rise, MatrixStack matrices, VertexConsumerProvider layers, int light, int overlay) {
        Mood mood = wyrm.mood();
        float ticks = wyrm.moodTicks() + tickDelta;
        float head = MathHelper.wrapDegrees(MathHelper.lerpAngleDegrees(tickDelta, wyrm.prevHeadYaw, wyrm.headYaw) - turn);
        float looks = MathHelper.clamp(head, -50.0F, 50.0F);
        float climbs = (float) (wyrm.getY() - wyrm.prevY);
        float along = (float) Math.hypot(wyrm.getX() - wyrm.prevX, wyrm.getZ() - wyrm.prevZ);
        float pitch = switch (mood) {
            case CIRCLES -> 4.0F * sin(time * 0.11F);
            case REARS -> 22.0F;
            case LUNGES -> 4.0F;
            case WARNS, STARES -> -6.0F;
            case BURROWS, LEAPS -> (float) Math.toDegrees(MathHelper.atan2(climbs, Math.max(along, 0.08F)));
            case DAZED -> -14.0F + 5.0F * sin(time * 0.22F);
        };
        float roll = mood == Mood.DAZED ? 14.0F * sin(time * 0.16F) : 0.0F;
        float gape = switch (mood) {
            case CIRCLES -> 0.05F + 0.05F * sin(time * 0.09F);
            case REARS -> Math.min(0.75F, ticks * 0.06F);
            case LUNGES -> 0.85F;
            case WARNS, STARES -> 0.22F + 0.04F * sin(time * 0.8F);
            case BURROWS -> 0.0F;
            case LEAPS -> 0.6F;
            case DAZED -> 0.4F;
        };
        if (wyrm.isDead()) {
            pitch = -10.0F;
            gape = 0.55F;
        }

        Mesh mesh = Meshes.get("saltwyrm_head").rest();
        mesh.part("jaw").turn(-gape, 0.0F, 0.0F);
        float frill = wyrm.frill(tickDelta);
        float shiver = frill * 0.05F * sin(time * 2.3F);
        mesh.part("right_frill").turn(0.0F, -0.62F + 1.1F * frill + shiver, 0.0F);
        mesh.part("left_frill").turn(0.0F, 0.62F - 1.1F * frill - shiver, 0.0F);
        mesh.part("right_frill").scale = 0.62F + 0.5F * frill;
        mesh.part("left_frill").scale = 0.62F + 0.5F * frill;

        matrices.push();
        matrices.translate(0.0, rise + HALF_PIECE, 0.0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - turn - looks));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
        matrices.translate(0.0F, -HALF_PIECE, 0.0F);
        mesh.draw(matrices, layers, light, overlay, WHITE);
        matrices.pop();

        if (!wyrm.isDead() && (mood == Mood.WARNS || mood == Mood.STARES)) {
            shine(wyrm, tickDelta, time, turn + looks, rise, mood == Mood.STARES ? 1.0F : MathHelper.clamp(ticks / 36.0F, 0.0F, 0.6F));
        }
    }

    /** Light falls out of its eyes. It blinds whoever stands in it. */
    private static void shine(SaltwyrmEntity wyrm, float tickDelta, float time, float yaw, double rise, float strength) {
        Vec3d ahead = Vec3d.fromPolar(6.0F, yaw);
        Vec3d right = Vec3d.fromPolar(0.0F, yaw + 90.0F);
        Vec3d brow = wyrm.getLerpedPos(tickDelta).add(0.0, rise + 0.82, 0.0).add(ahead.multiply(0.62));
        float pulse = strength * (0.85F + 0.15F * sin(time * 0.9F));
        FxStage.sketch(wyrm, canvas -> {
            Vec3d toViewer = canvas.eye().subtract(brow).normalize();
            double glare = strength * Math.pow(Math.max(0.0, ahead.dotProduct(toViewer)), 6.0);
            for (int side = 1; side >= -1; side -= 2) {
                Vec3d eye = brow.add(right.multiply(0.6 * side));
                Vec3d before = eye.add(toViewer.multiply(0.4));
                canvas.sprite(FxTexture.GLOW, Blend.GLOW, before, (0.75 + 1.5 * glare) * pulse, 0.0, AMBER, 0.8F * pulse);
                canvas.sprite(FxTexture.FLARE, Blend.GLOW, before, (0.9 + 1.9 * glare) * pulse, time * 0.02F * side, glare > 0.5 ? PALE : AMBER, 0.6F * pulse);
                Vec3d end = eye.add(ahead.multiply(15.0 * strength)).add(right.multiply(0.5 * side));
                canvas.lightCone(eye, end, 0.14, 2.1 * strength, AMBER, 0.36F * pulse);
                canvas.lightCone(eye, end, 0.08, 0.7 * strength, PALE, 0.42F * pulse);
            }
        });
    }

    @Override
    public Identifier getTexture(SaltwyrmEntity wyrm) {
        return Meshes.get("saltwyrm_head").texture();
    }
}
