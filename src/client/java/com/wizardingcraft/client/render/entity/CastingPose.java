package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.spell.SpellFocus;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** How far everybody who is casting has raised their wand. */
public final class CastingPose {
    private static final float RAISE_SPEED = 0.55F;
    private static final float LOWER_SPEED = 0.25F;
    /** Straight ahead is a quarter turn up from hanging down. A little less looks relaxed. */
    private static final float LEVEL = -1.45F;
    private static final float WAND_ALONG_ARM = -72.0F;

    /** Ticks a flick of the wrist takes: up, sharply down, and back. */
    private static final float WIND_UP_TICKS = 1.5F;
    private static final float SNAP_TICKS = 3.5F;
    private static final int FLICK_TICKS = 8;
    private static final float WIND_UP_DEGREES = 26.0F;
    private static final float SNAP_DEGREES = -12.0F;
    /** A caster's own flick starts at the click. The server's word that it worked comes this much later at most. */
    private static final int ECHO_TICKS = 16;

    private static final Map<Integer, Raise> RAISES = new HashMap<>();

    private static final class Raise {
        private float previous;
        private float height;
        private int ticksLeft;
        private int sinceFlick = ECHO_TICKS;
    }

    private CastingPose() {
    }

    /** Raises somebody's wand for at least this many ticks. */
    public static void raise(int entityId, int ticks) {
        Raise raise = RAISES.computeIfAbsent(entityId, id -> new Raise());
        raise.ticksLeft = Math.max(raise.ticksLeft, ticks);
    }

    /** Keeps it up for exactly this long from now, for spells that are held until the server says otherwise. */
    public static void hold(int entityId, int ticks) {
        RAISES.computeIfAbsent(entityId, id -> new Raise()).ticksLeft = ticks;
    }

    /** The turn of the wrist that sets a spell loose. */
    public static void flick(int entityId) {
        Raise raise = RAISES.computeIfAbsent(entityId, id -> new Raise());
        raise.sinceFlick = 0;
        raise.ticksLeft = Math.max(raise.ticksLeft, FLICK_TICKS);
    }

    /** The server says that somebody has cast. Does nothing for a cast that is on the screen already. */
    public static void echo(int entityId) {
        Raise raise = RAISES.get(entityId);
        if (raise == null || raise.sinceFlick >= ECHO_TICKS) {
            flick(entityId);
        }
    }

    public static void tick() {
        for (Iterator<Raise> raises = RAISES.values().iterator(); raises.hasNext(); ) {
            Raise raise = raises.next();
            raise.previous = raise.height;
            raise.sinceFlick = Math.min(raise.sinceFlick + 1, ECHO_TICKS);
            if (raise.ticksLeft > 0) {
                raise.ticksLeft--;
                raise.height += (1.0F - raise.height) * RAISE_SPEED;
            } else {
                raise.height -= raise.height * LOWER_SPEED;
                if (raise.height < 0.01F) {
                    raises.remove();
                }
            }
        }
    }

    private static float heightOf(Entity entity) {
        Raise raise = RAISES.get(entity.getId());
        if (raise == null) {
            return 0.0F;
        }
        return MathHelper.lerp(tickDelta(), raise.previous, raise.height);
    }

    /** How far a flick has turned the wand from where it should point, in degrees. Positive is up. */
    private static float flickOf(Entity entity) {
        Raise raise = RAISES.get(entity.getId());
        float t = raise == null ? FLICK_TICKS : raise.sinceFlick + tickDelta();
        float up = WIND_UP_DEGREES * Ease.smooth(0.0F, WIND_UP_TICKS, t);
        float down = (SNAP_DEGREES - WIND_UP_DEGREES) * Ease.smooth(WIND_UP_TICKS, SNAP_TICKS, t);
        float back = -SNAP_DEGREES * Ease.smooth(SNAP_TICKS, FLICK_TICKS, t);
        return t >= FLICK_TICKS ? 0.0F : up + down + back;
    }

    private static float tickDelta() {
        return MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(false);
    }

    /** Swings the wand arm up to where its owner looks. */
    public static void raiseArm(LivingEntity entity, BipedEntityModel<?> model) {
        float height = heightOf(entity);
        if (height <= 0.0F) {
            return;
        }
        boolean right = (entity.getMainArm() == Arm.RIGHT) == (entity.getMainHandStack().getItem() instanceof SpellFocus);
        ModelPart arm = right ? model.rightArm : model.leftArm;
        float flick = flickOf(entity) * 0.7F * MathHelper.RADIANS_PER_DEGREE;
        arm.pitch = MathHelper.lerp(height, arm.pitch, model.head.pitch + LEVEL - flick);
        arm.yaw = MathHelper.lerp(height, arm.yaw, model.head.yaw + (right ? -0.08F : 0.08F));
        arm.roll = MathHelper.lerp(height, arm.roll, 0.0F);
    }

    /** Turns a held wand so that it points where the raised arm does. */
    public static void turnWand(LivingEntity entity, ModelTransformationMode mode, boolean leftHanded, MatrixStack matrices) {
        float height = Ease.clamp(heightOf(entity));
        if (height <= 0.0F) {
            return;
        }
        if (mode.isFirstPerson()) {
            float side = leftHanded ? -1.0F : 1.0F;
            matrices.translate(-0.09F * side * height, 0.07F * height, -0.1F * height);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(9.0F * side * height));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-6.0F * height + flickOf(entity)));
        } else {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(WAND_ALONG_ARM * height + 0.5F * flickOf(entity)));
        }
    }

    public static void reset() {
        RAISES.clear();
    }
}
