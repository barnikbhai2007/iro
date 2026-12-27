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
import com.wizardingcraft.spell.RuneCircle;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/**
 * Skerrywick's magic circle. It writes itself into the air in one sweep, then its layers turn against
 * each other at different depths until it bursts outward and is gone.
 */
public final class RuneCircleFx extends SpellFx {
    private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
    private static final float WRITING_TICKS = 9.0F;
    private static final float CLOSING_TICKS = 7.0F;

    public RuneCircleFx(SpellVfxPayload effect) {
        super(effect);
    }

    static FxTexture drawingOf(RuneCircle circle) {
        return switch (circle) {
            case COMPASS -> FxTexture.CIRCLE_COMPASS;
            case WARD -> FxTexture.CIRCLE_WARD;
            case LOCK -> FxTexture.CIRCLE_LOCK;
            case TIDE -> FxTexture.CIRCLE_TIDE;
            case STRIKE -> FxTexture.CIRCLE_STRIKE;
        };
    }

    private Vec3d facing(Vec3d from, Vec3d to) {
        Vec3d toTarget = to.subtract(from);
        return toTarget.lengthSquared() < 1.0E-4 ? UP : toTarget.normalize();
    }

    @Override
    protected void act(ClientWorld world) {
        Random random = FxStage.random();
        Vec3d center = origin();
        Vec3d facing = facing(center, target());
        Basis plane = Basis.facing(facing);
        double radius = effect.intensity();
        Look mote = Look.of(Shape.SPARKLE, Blend.GLOW).colors(Ease.hot(effect.primaryColor()), effect.secondaryColor())
                .size(0.05 + 0.05 * radius, 0.01).drag(0.95F).life(14, 30).twinkles();
        for (int i = FxStage.count(radius * 1.6); i > 0; i--) {
            Vec3d spot = center.add(plane.at(random.nextDouble() * Math.PI * 2.0, radius * (0.5 + 0.5 * random.nextDouble())));
            mote.spawn(spot, facing.multiply(0.02 + 0.05 * random.nextDouble()));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        Vec3d center = origin(canvas);
        Vec3d facing = facing(center, target(canvas));
        Basis plane = Basis.facing(facing);
        float written = Ease.smooth(0.0F, WRITING_TICKS, t);
        float open = presence(canvas, 2.0F, CLOSING_TICKS);
        // Presence falls from 1 to 0 as the circle closes, and that is when it grows.
        double burst = t < WRITING_TICKS ? 1.0 : 1.0 + 0.35 * (1.0F - open);
        double radius = effect.intensity() * (0.82 + 0.18 * Ease.outBack(t / WRITING_TICKS)) * burst;
        float pulse = 0.88F + 0.12F * (float) Math.sin(t * 0.35);
        int primary = effect.primaryColor();
        int hot = Ease.hot(primary);
        FxTexture drawing = drawingOf(effect.circle());

        canvas.disc(FxTexture.SOFT, Blend.BODY, center, facing, radius * 1.05, 0.0, primary, open * 0.28F * written);
        layer(canvas, FxTexture.CIRCLE_OUTER, center, plane, radius, t * 0.018, written, primary, hot, open * pulse);
        Vec3d raised = center.add(facing.multiply(0.09 * radius));
        layer(canvas, drawing, raised, plane, radius * 0.76, -t * 0.032, Ease.smooth(0.25F, 1.15F, t / WRITING_TICKS),
                Ease.mix(primary, effect.secondaryColor(), 0.3F), hot, open);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, raised, radius * 0.9, 0.0, primary, open * 0.35F * pulse);

        if (written < 1.0F) {
            // The point of light that draws the outer band.
            Vec3d pen = center.add(plane.at(t * 0.018 + written * Math.PI * 2.0, radius * 0.95));
            canvas.sprite(FxTexture.FLARE, Blend.GLOW, pen, 0.35 * radius, t * 0.2, 0xFFFFFF, 1.0F - written * 0.5F);
        }
    }

    private static void layer(FxCanvas canvas, FxTexture texture, Vec3d center, Basis plane, double radius, double angle, float drawn,
                              int color, int hot, float alpha) {
        canvas.sweptDisc(texture, Blend.BODY, center, plane, radius, angle, drawn, color, alpha * 0.9F);
        canvas.sweptDisc(texture, Blend.GLOW, center, plane, radius, angle, drawn, Ease.mix(color, hot, 0.12F), alpha * 0.8F);
    }
}
