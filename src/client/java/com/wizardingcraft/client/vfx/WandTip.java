package com.wizardingcraft.client.vfx;

import com.wizardingcraft.item.WandItem;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.spell.SpellDuelist;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Finds the tip of a held wand as it appears on this screen, so that magic comes out of it exactly.
 *
 * <p>Whenever a wand is drawn, the place its tip ended up is noted, swing and all. The formulas below only
 * stand in for wands that were not drawn, such as one's own while the hand is hidden.
 */
public final class WandTip {
    /** In first person: blocks to the side, below and ahead of the eye, as the held item is drawn. */
    private static final double SIDE = 0.31;
    private static final double BELOW = 0.23;
    private static final double AHEAD = 1.455;
    /** Held items are always drawn with a 70 degree field of view, whatever the world uses. */
    private static final double HAND_VIEW_SCALE = 1.0 / Math.tan(Math.toRadians(35.0));

    /** On other players: where a raised arm starts, and how far the wand reaches from there. */
    private static final double SHOULDER_HEIGHT = 0.74;
    private static final double SHOULDER_SIDE = 0.34;
    private static final double REACH = 1.25;

    /** Sightings older than this many frames are not to be trusted. */
    private static final int FRESH_FRAMES = 2;

    private record Sighting(Vec3d offset, int frame) {
    }

    private static final Map<Integer, Sighting> SIGHTINGS = new HashMap<>();
    /** To the right of the eye, above it and ahead of it, before stretching. */
    private static @Nullable Sighting ownHand;
    private static final Matrix4f HAND_VIEW = new Matrix4f();
    private static @Nullable Vec3d worldOrigin;
    private static double worldViewScale = HAND_VIEW_SCALE;
    private static int frame;

    private WandTip() {
    }

    /** @param scale the vertical scale of the world's projection matrix this frame */
    public static void beginFrame(float scale) {
        worldViewScale = scale;
        frame++;
    }

    /** Entities drawn from here on stand in the world. Before and after, they may be in a menu or a shadow. */
    public static void beginEntities(WorldRenderContext context) {
        worldOrigin = context.camera().getPos();
    }

    public static void endEntities(WorldRenderContext context) {
        worldOrigin = null;
    }

    /** Notes the matrix the hands start from, which holds view bobbing that the world has as well. */
    public static void beginFirstPerson(Matrix4f view) {
        view.invert(HAND_VIEW);
    }

    /** A wand is about to be drawn with these matrices. */
    public static void note(LivingEntity holder, ItemStack wand, ModelTransformationMode mode, boolean leftHanded, MatrixStack matrices) {
        if (!mode.isFirstPerson() && worldOrigin == null || !(wand.getItem() instanceof WandItem item)) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        BakedModel model = client.getItemRenderer().getModel(wand, holder.getWorld(), holder, 0);
        matrices.push();
        model.getTransformation().getTransformation(mode).apply(leftHanded, matrices);
        matrices.translate(-0.5F, -0.5F, -0.5F);
        Vector3f tip = matrices.peek().getPositionMatrix().transformPosition(tipOf(item.kind()));
        matrices.pop();
        if (mode.isFirstPerson()) {
            HAND_VIEW.transformPosition(tip);
            ownHand = new Sighting(new Vec3d(tip.x, tip.y, -tip.z), frame);
        } else {
            float tickDelta = client.getRenderTickCounter().getTickDelta(false);
            SIGHTINGS.put(holder.getId(), new Sighting(worldOrigin.add(tip.x, tip.y, tip.z).subtract(holder.getLerpedPos(tickDelta)), frame));
        }
    }

    /** Where the tip is in the wand's own model, in blocks. */
    private static Vector3f tipOf(WandKind kind) {
        return switch (kind) {
            case DRIFTWOOD -> new Vector3f(8.0F, 9.5F, -9.0F).div(16.0F);
            case ASHWOOD -> new Vector3f(8.0F, 8.0F, -9.0F).div(16.0F);
            case BLACKTHORN -> new Vector3f(8.0F, 7.8F, -11.0F).div(16.0F);
            case LODESTAR -> new Vector3f(8.0F, 8.0F, -10.5F).div(16.0F);
        };
    }

    /** Or wherever else its spells come from, if it casts them without a wand. */
    public static Vec3d of(Entity holder, float tickDelta) {
        if (holder instanceof SpellDuelist duelist) {
            return duelist.spellSource(tickDelta);
        }
        double side = holder instanceof LivingEntity living && living.getMainArm() == Arm.LEFT ? -1.0 : 1.0;
        Camera camera = MinecraftClient.getInstance().gameRenderer.getCamera();
        if (holder == camera.getFocusedEntity() && !camera.isThirdPerson()) {
            Vec3d tip = isFresh(ownHand) ? ownHand.offset : new Vec3d(side * SIDE, -BELOW, AHEAD);
            // The world is seen through a wider or narrower lens than the hand, so the offsets are
            // stretched until both land on the same spot of the screen.
            double stretch = HAND_VIEW_SCALE / worldViewScale;
            Vec3d right = new Vec3d(camera.getDiagonalPlane()).multiply(-tip.x * stretch);
            Vec3d up = new Vec3d(camera.getVerticalPlane()).multiply(tip.y * stretch);
            Vec3d ahead = new Vec3d(camera.getHorizontalPlane()).multiply(tip.z);
            return camera.getPos().add(right).add(up).add(ahead);
        }
        Sighting sighting = SIGHTINGS.get(holder.getId());
        if (isFresh(sighting)) {
            return holder.getLerpedPos(tickDelta).add(sighting.offset);
        }
        float bodyYaw = holder instanceof LivingEntity living
                ? MathHelper.lerpAngleDegrees(tickDelta, living.prevBodyYaw, living.bodyYaw)
                : holder.getYaw(tickDelta);
        double turn = Math.toRadians(bodyYaw);
        Vec3d shoulder = holder.getLerpedPos(tickDelta).add(
                -Math.cos(turn) * SHOULDER_SIDE * side, holder.getHeight() * SHOULDER_HEIGHT, -Math.sin(turn) * SHOULDER_SIDE * side);
        return shoulder.add(holder.getRotationVec(tickDelta).multiply(REACH));
    }

    private static boolean isFresh(@Nullable Sighting sighting) {
        return sighting != null && frame - sighting.frame <= FRESH_FRAMES;
    }

    public static void reset() {
        SIGHTINGS.clear();
        ownHand = null;
    }
}
