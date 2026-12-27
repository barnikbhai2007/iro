package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/** Tomfoolery: a striped paper hat that sits on somebody's head for as long as they cannot take themselves seriously. */
public final class PartyHatFx extends SpellFx {
    private static final float POP_TICKS = 6.0F;
    private static final int STRIPES = 5;
    private static final int SIDES = 8;
    private static final int GOLD = 0xFFD23F;
    /** Shares of the wearer's width: how wide the hat is at the brim, and how high. */
    private static final double RADIUS = 0.36;
    private static final double HEIGHT = 0.95;

    public PartyHatFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        Entity wearer = originEntity();
        if (wearer == null) {
            return;
        }
        boolean isOver = ticksLeft() <= 1 || wearer instanceof LivingEntity living && living.isDead();
        if (isOver || age == 0) {
            Vec3d top = wearer.getPos().add(0.0, wearer.getHeight(), 0.0);
            for (int i = FxStage.count(12.0); i > 0; i--) {
                int color = ConfettiFx.COLORS[i % ConfettiFx.COLORS.length];
                Look.of(Shape.CHIP, Blend.BODY).colors(color, color).size(0.07, 0.05).gravity(0.018F).drag(0.9F).life(18, 34).spin(0.4F).bounces().lingers()
                        .spawn(top, FxStage.randomDirection().multiply(0.12).add(0.0, 0.12, 0.0));
            }
        }
        if (isOver) {
            endWithin(1);
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        Entity wearer = originEntity();
        if (wearer == null) {
            return;
        }
        float t = age(canvas);
        double size = wearer.getWidth() * Ease.outBack(t / POP_TICKS);
        double yaw = Math.toRadians(wearer.getYaw(canvas.tickDelta()));
        // It never sits quite straight, and nods when its wearer hops.
        double lean = 0.2 + 0.1 * Math.sin(t * 0.4) + Math.clamp(wearer.getVelocity().y, -0.4, 0.4) * 0.5;
        Vec3d axis = new Vec3d(Math.cos(yaw) * lean, 1.0, Math.sin(yaw) * lean).normalize();
        Vec3d brim = wearer.getLerpedPos(canvas.tickDelta()).add(0.0, wearer.getHeight() - 0.02, 0.0);
        for (int stripe = 0; stripe < STRIPES; stripe++) {
            double low = (double) stripe / STRIPES;
            double high = (stripe + 1.0) / STRIPES;
            double[][] band = {{RADIUS * (1.0 - low), HEIGHT * low}, {RADIUS * (1.0 - high), HEIGHT * high}};
            int color = stripe % 2 == 0 ? effect.primaryColor() : effect.secondaryColor();
            Solids.lathe(canvas, Blend.BODY, brim, axis, band, size, SIDES, t * 0.02, color, 1.0F);
        }
        Solids.lathe(canvas, Blend.BODY, brim, axis, new double[][] {{RADIUS * 1.12, -0.03}, {RADIUS * 1.12, 0.07}, {RADIUS * 0.9, 0.09}}, size, SIDES, t * 0.02, GOLD, 1.0F);
        Solids.ball(canvas, Blend.BODY, brim.add(axis.multiply(HEIGHT * size)), axis, 0.13 * size, t * 0.1, GOLD, 1.0F);
    }
}
