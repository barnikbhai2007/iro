package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Time runs back: a golden dial lies around somebody like a belt, its hands race the wrong way, and water rains upward. */
public final class EbbFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    private static final int HOURS = 12;
    private static final double TURNS = 3.0;
    private static final int DARK_GOLD = 0x8A5510;

    public EbbFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        Random random = FxStage.random();
        if (ticksLeft() < 8) {
            return;
        }
        for (int i = FxStage.count(5.0); i > 0; i--) {
            double angle = random.nextDouble() * TAU;
            Vec3d out = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
            double reach = effect.intensity() * (0.7 + 0.5 * random.nextDouble());
            boolean water = i % 2 == 0;
            Look look = water ? Look.of(Shape.DROPLET, Blend.BODY).colors(effect.secondaryColor(), 0xFFFFFF).size(0.09, 0.05)
                    : Look.of(Shape.SPARKLE, Blend.GLOW).colors(effect.primaryColor(), Ease.deep(effect.primaryColor())).size(0.14, 0.03).twinkles();
            look.life(14, 26).gravity(-0.006F).drag(0.96F).spawn(origin().add(out.multiply(reach)).add(0.0, -0.9 + 0.8 * random.nextDouble(), 0.0),
                    new Vec3d(out.z * 0.1, 0.05 + 0.05 * random.nextDouble(), -out.x * 0.1));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float shown = presence(canvas, 4.0F, 9.0F);
        Vec3d middle = origin(canvas);
        double radius = effect.intensity() * Ease.outBack(Math.min(1.0F, t / 7.0F));
        int gold = effect.primaryColor();
        int deep = Ease.deep(gold);
        Basis dial = Basis.facing(new Vec3d(0.16 * Math.sin(t * 0.09), 1.0, 0.16 * Math.cos(t * 0.09)).normalize());

        canvas.disc(FxTexture.GLOW, Blend.GLOW, middle, new Vec3d(0.0, 1.0, 0.0), radius * 1.5, 0.0, deep, shown * 0.5F);
        canvas.hoop(Blend.BODY, middle, dial, radius, 0.16, DARK_GOLD, shown);
        canvas.hoop(Blend.GLOW, middle, dial, radius, 0.12, gold, shown);
        canvas.hoop(Blend.GLOW, middle, dial, radius * 0.76, 0.05, gold, shown * 0.7F);
        // The part of the dial that is left shrinks as the time is taken back.
        canvas.sweptDisc(FxTexture.CIRCLE_COMPASS, Blend.GLOW, middle, dial, radius * 0.98, 0.0, 1.0F - 0.85F * progress(canvas), gold, shown * 0.6F);
        for (int hour = 0; hour < HOURS; hour++) {
            double angle = hour * TAU / HOURS;
            boolean quarter = hour % 3 == 0;
            canvas.line(middle.add(dial.at(angle, radius * (quarter ? 0.8 : 0.88))), middle.add(dial.at(angle, radius * (quarter ? 1.12 : 1.02))), quarter ? 0.045 : 0.022,
                    quarter ? effect.secondaryColor() : gold, shown);
        }
        double back = -TAU * TURNS * Ease.smooth(0.0F, 1.0F, progress(canvas));
        drawHand(canvas, middle, dial, back, radius * 0.92, 0.05, gold, shown);
        drawHand(canvas, middle, dial, back / HOURS + 1.2, radius * 0.6, 0.07, effect.secondaryColor(), shown);

        // Two wider rings that tumble around it.
        for (int ring = 0; ring < 2; ring++) {
            double tumble = t * (ring == 0 ? 0.13 : -0.1) + ring * 1.3;
            Basis plane = Basis.facing(new Vec3d(Math.sin(tumble), 0.55, Math.cos(tumble)).normalize());
            canvas.hoop(Blend.BODY, middle, plane, radius * (1.16 + 0.12 * ring), 0.07, DARK_GOLD, shown * 0.8F);
            canvas.hoop(Blend.GLOW, middle, plane, radius * (1.16 + 0.12 * ring), 0.06, gold, shown * 0.9F);
        }
    }

    private static void drawHand(FxCanvas canvas, Vec3d middle, Basis dial, double angle, double length, double width, int rgb, float shown) {
        Vec3d tip = middle.add(dial.at(angle, length));
        canvas.line(middle.add(dial.at(angle, -length * 0.15)), tip, width, rgb, shown);
        canvas.sprite(FxTexture.SHAPES, Blend.GLOW, Shape.STAR.ordinal(), tip, width * 2.4, angle, rgb, shown);
        // What it has just swept over still glows.
        for (int wake = 1; wake <= 5; wake++) {
            canvas.line(middle.add(dial.at(angle + wake * 0.09, length * 0.3)), middle.add(dial.at(angle + wake * 0.09, length)), width * 0.8, Ease.deep(rgb), shown * (0.5F - 0.09F * wake));
        }
    }
}
