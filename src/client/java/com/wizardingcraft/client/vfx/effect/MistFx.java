package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Lamplit mist that winds itself up around a wand tip while a spell is held back. */
public final class MistFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    private static final int STRANDS = 5;
    private static final int STRAND_POINTS = 18;
    private static final int INWARD_TICKS = 11;
    private static final float FULL = 0.97F;
    private static final float PULSE_TICKS = 12.0F;

    private float gathered;
    private float previous;
    private float turn;
    private float previousTurn;

    public MistFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        previous = gathered;
        gathered += (effect.intensity() - gathered) * 0.3F;
        previousTurn = turn;
        turn += 0.12F + 0.2F * gathered;
        Vec3d tip = origin();
        double reach = 0.45 + 0.6 * gathered;
        Look mist = Look.smoke(effect.primaryColor()).size(0.24, 0.06).alpha(0.4F).life(INWARD_TICKS - 2, INWARD_TICKS).drag(1.0F).gravity(0.0F).fadeIn(0.4F);
        Look mote = Look.of(Shape.SPARKLE, Blend.GLOW).colors(effect.secondaryColor(), effect.primaryColor()).size(0.09, 0.03)
                .life(INWARD_TICKS - 2, INWARD_TICKS).drag(1.0F).gravity(0.0F).twinkles();
        for (int i = FxStage.count(2.0 + 4.0 * gathered); i > 0; i--) {
            Vec3d out = FxStage.randomDirection();
            Vec3d from = out.multiply(reach * (0.7 + 0.5 * FxStage.random().nextDouble()));
            // Straight in, and a little to one side, so that it curls up on the way.
            Vec3d inward = from.multiply(-1.0 / INWARD_TICKS).add(new Vec3d(-out.z, 0.0, out.x).multiply(0.03));
            (i % 2 == 0 ? mote : mist).spawn(tip.add(from), inward);
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float charge = MathHelper.lerp(canvas.tickDelta(), previous, gathered);
        float turned = MathHelper.lerp(canvas.tickDelta(), previousTurn, turn);
        float shown = presence(canvas, 3.0F, 3.0F);
        Vec3d tip = origin(canvas);
        Vec3d ahead = target(canvas).subtract(tip).normalize();
        Basis across = Basis.facing(ahead);
        int primary = effect.primaryColor();
        int secondary = effect.secondaryColor();

        double reach = 0.3 + 0.5 * charge;
        for (int strand = 0; strand < STRANDS; strand++) {
            Vec3d[] path = new Vec3d[STRAND_POINTS + 1];
            for (int i = 0; i <= STRAND_POINTS; i++) {
                double inward = (double) i / STRAND_POINTS;
                double out = (1.0 - inward) * (1.0 - inward * 0.35);
                path[i] = tip.add(across.at(strand * TAU / STRANDS + turned + inward * 3.4, reach * out)).add(ahead.multiply(0.4 * reach * out));
            }
            canvas.ribbon(FxTexture.WISP, Blend.BODY, path, 0.1, Taper.TAIL, primary, primary, shown * 0.55F, -t * 0.05, 1.0);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, path, 0.035, Taper.TAIL, primary, secondary, shown * (0.4F + 0.6F * charge), 0.0, 1.0);
        }

        float flicker = Ease.flicker(t, 2.0F);
        double circle = 0.12 + 0.42 * charge;
        Vec3d plate = tip.add(ahead.multiply(0.22));
        canvas.disc(FxTexture.CIRCLE_TIDE, Blend.BODY, plate, ahead, circle, turned * 0.4, primary, shown * charge * 0.6F);
        canvas.disc(FxTexture.CIRCLE_TIDE, Blend.GLOW, plate, ahead, circle, turned * 0.4, secondary, shown * charge * 0.9F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, tip, (0.25 + 0.55 * charge) * flicker, 0.0, primary, shown * 0.9F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, tip, (0.14 + 0.34 * charge) / flicker, t * 0.05, secondary, shown);
        if (charge > FULL) {
            float pulse = t % PULSE_TICKS / PULSE_TICKS;
            canvas.disc(FxTexture.RING, Blend.GLOW, plate, ahead, circle * (1.0 + 1.1 * Ease.out(pulse)), t, secondary, shown * (1.0F - pulse));
        }
    }
}
