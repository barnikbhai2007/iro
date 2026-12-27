package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.entity.galeball.CinderEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.ArrayDeque;
import java.util.Deque;

/** What the Cinder leaves behind: embers, a thread of smoke, and a tongue of fire when it is thrown hard. */
public final class CinderFx extends Fx {
    private static final int POINTS = 13;
    private static final int PALE = 0xFFE9A8;
    private static final int GOLD = 0xFFC23E;
    private static final int ORANGE = 0xFF8A1E;
    private static final int RED = 0xE8430A;
    private static final int SMOKE = 0x6E655E;
    /** Its glow grows with the distance, so that nobody loses it from the far end of the field. */
    private static final double GLOW = 0.5;
    private static final double GLOW_PER_BLOCK = 0.011;

    private final CinderEntity ball;
    private final Deque<Vec3d> path = new ArrayDeque<>();

    public CinderFx(CinderEntity ball) {
        this.ball = ball;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        if (ball.isRemoved()) {
            return false;
        }
        path.addLast(ball.middle());
        while (path.size() > POINTS) {
            path.removeFirst();
        }
        Random random = FxStage.random();
        Vec3d way = ball.getVelocity();
        double speed = way.length();
        for (int i = FxStage.count(1.0 + speed * 5.0); i > 0; i--) {
            // The picture shows it on its way through this tick, so everything starts from where it was a tick ago.
            Vec3d from = ball.middle().subtract(way.multiply(1.0 + random.nextDouble())).add(FxStage.randomDirection().multiply(0.22));
            shed(from, way.multiply(0.25));
        }
        if (speed > 0.25 || age % 5 == 0) {
            Look.smoke(SMOKE).size(0.12, 0.5).alpha(0.32F).life(16, 28)
                    .spawn(ball.middle().subtract(way.multiply(1.5)), way.multiply(0.1).add(0.0, 0.02, 0.0));
        }
        return true;
    }

    private static void shed(Vec3d from, Vec3d push) {
        Look look = FxStage.random().nextInt(3) == 0
                ? Look.of(Shape.SPARKLE, Blend.GLOW).colors(PALE, ORANGE).size(0.11, 0.02).gravity(-0.002F).drag(0.9F).life(12, 26).twinkles()
                : Look.spark(GOLD, RED).size(0.045, 0.015).gravity(0.008F).drag(0.92F).life(12, 26).stretch(1.4F);
        look.spawn(from, push.add(FxStage.randomDirection().multiply(0.035)));
    }

    /** Whoever has it under their arm is followed by a few embers, so that everybody sees who to go for. */
    public static void smoulder(LivingEntity carrier) {
        Vec3d way = carrier.getVehicle() != null ? carrier.getVehicle().getVelocity() : Vec3d.ZERO;
        Vec3d hip = carrier.getPos().add(0.0, carrier.getHeight() * 0.42, 0.0).add(Vec3d.fromPolar(0.0F, carrier.getBodyYaw() + 90.0F).multiply(0.42));
        for (int i = FxStage.count(1.0 + 2.0 * way.length()); i > 0; i--) {
            shed(hip.subtract(way.multiply(1.0 + FxStage.random().nextDouble())).add(FxStage.randomDirection().multiply(0.14)), way.multiply(0.3));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float tickDelta = canvas.tickDelta();
        Vec3d here = ball.getLerpedPos(tickDelta).add(0.0, ball.getHeight() / 2.0, 0.0);
        float heat = Ease.smooth(0.3F, 1.2F, (float) ball.getVelocity().length());
        float flicker = Ease.flicker(age + tickDelta, ball.getId());
        double size = (GLOW + here.distanceTo(canvas.eye()) * GLOW_PER_BLOCK) * flicker;
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, here, size * 1.5, 0.0, ORANGE, 0.55F, 0.35);
        if (path.size() < 3 || heat <= 0.0F) {
            return;
        }
        Vec3d[] trail = path.toArray(Vec3d[]::new);
        trail[trail.length - 1] = here;
        double scroll = -(age + tickDelta) * 0.14;
        canvas.ribbon(FxTexture.WISP, Blend.BODY, trail, 0.36, Taper.TAIL, RED, ORANGE, heat * 0.9F, scroll, 2.0);
        canvas.ribbon(FxTexture.PLAIN, Blend.BODY, trail, 0.1, Taper.TAIL, ORANGE, PALE, heat * 0.9F, 0.0, 1.0);
        canvas.ribbon(FxTexture.WISP, Blend.GLOW, trail, 0.48, Taper.TAIL, RED, ORANGE, heat * 0.5F, scroll * 0.7, 2.6);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, here, size * 1.2, (age + tickDelta) * 0.05, GOLD, heat * 0.5F, 0.35);
    }
}
