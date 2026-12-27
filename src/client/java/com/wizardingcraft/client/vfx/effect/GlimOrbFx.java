package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.item.artifact.GlimjarItem;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/** The orb that floats beside whoever holds a full Glimjar. It grows while the light arrives and shrinks as it leaves. */
public final class GlimOrbFx extends Fx {
    private static final double SIZE = 0.13;
    private static final int GROW_TICKS = 22;

    private final PlayerEntity holder;
    private float grown;
    private float before;

    public GlimOrbFx(PlayerEntity holder) {
        this.holder = holder;
    }

    public static boolean isHeldBy(PlayerEntity player) {
        return GlimjarItem.isFull(player.getMainHandStack()) || GlimjarItem.isFull(player.getOffHandStack());
    }

    public PlayerEntity holder() {
        return holder;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        before = grown;
        boolean held = !holder.isRemoved() && holder.getWorld() == world && isHeldBy(holder);
        grown = Math.clamp(grown + (held ? 1.0F : -2.0F) / GROW_TICKS, 0.0F, 1.0F);
        return held || grown > 0.0F;
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float share = Ease.outBack(before + (grown - before) * canvas.tickDelta());
        if (share <= 0.01F) {
            return;
        }
        boolean mainHand = GlimjarItem.isFull(holder.getMainHandStack());
        Hand hand = mainHand || !GlimjarItem.isFull(holder.getOffHandStack()) ? Hand.MAIN_HAND : Hand.OFF_HAND;
        double side = (holder.getMainArm() == Arm.RIGHT) == (hand == Hand.MAIN_HAND) ? 1.0 : -1.0;
        float yaw = (float) Math.toRadians(holder.getYaw(canvas.tickDelta()));
        Vec3d ahead = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
        Vec3d right = new Vec3d(-ahead.z, 0.0, ahead.x);
        double bob = 0.05 * Math.sin(canvas.time() * 0.09);
        Vec3d at = holder.getCameraPosVec(canvas.tickDelta()).add(ahead.multiply(0.95)).add(right.multiply(0.62 * side)).add(0.0, 0.05 + bob, 0.0);
        GoldenOrb.draw(canvas, at, SIZE * share, 0.0);
    }
}
