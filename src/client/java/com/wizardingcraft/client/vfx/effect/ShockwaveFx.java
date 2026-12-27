package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.GroundPatch;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** A ring that races outward over the ground, hugging every step and kicking up dust as it goes. */
public final class ShockwaveFx extends SpellFx {
    private static final double GROUND_REACH = 2.5;
    private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
    private static final Basis LEVEL = Basis.facing(UP);
    /** How many blocks its trail reaches back. */
    private static final double TRAIL = 1.3;

    private GroundPatch ground;

    public ShockwaveFx(SpellVfxPayload effect) {
        super(effect);
    }

    private double radiusAt(float progress) {
        return 0.3 + effect.intensity() * Ease.out(progress);
    }

    @Override
    protected void act(ClientWorld world) {
        if (ground == null) {
            ground = GroundPatch.find(world, origin(), effect.intensity() + 1.0, GROUND_REACH);
        }
        if (ground.isEmpty()) {
            return;
        }
        float p = (float) age / effect.durationTicks();
        double radius = radiusAt(p);
        Random random = FxStage.random();
        Look ember = Look.spark(Ease.hot(effect.primaryColor()), effect.secondaryColor()).size(0.05, 0.01);
        for (int i = FxStage.count(radius * 3.2 * (1.0F - p)); i > 0; i--) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            Vec3d outward = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
            Vec3d spot = origin().add(outward.multiply(radius));
            BlockPos below = BlockPos.ofFloored(spot.x, spot.y - 0.4, spot.z);
            int earth = world.getBlockState(below).getMapColor(world, below).color;
            if (earth != 0) {
                Look.smoke(Ease.mix(earth, 0xD8D0C0, 0.45F)).alpha(0.5F).size(0.25, 0.8).life(14, 28)
                        .spawn(spot.add(0.0, 0.12, 0.0), outward.multiply(0.12 + 0.1 * random.nextDouble()).add(0.0, 0.035, 0.0));
            }
            if (i % 3 == 0) {
                ember.spawn(spot.add(0.0, 0.1, 0.0), outward.multiply(0.14).add(0.0, 0.12 + 0.12 * random.nextDouble(), 0.0));
            }
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float p = progress(canvas);
        float fade = (1.0F - p) * (1.0F + p);
        ring(canvas, radiusAt(p), fade);
        float late = p * 1.35F - 0.35F;
        if (late > 0.0F) {
            ring(canvas, radiusAt(late) * 0.92, (1.0F - late) * 0.5F);
        }
        float flash = 1.0F - Ease.smooth(0.0F, 0.45F, p);
        if (ground == null || ground.isEmpty()) {
            canvas.disc(FxTexture.GLOW, Blend.GLOW, origin(canvas), UP, effect.intensity() * 0.9, 0.0, effect.primaryColor(), flash * 0.6F);
        } else {
            canvas.decal(ground, FxTexture.GLOW, Blend.GLOW, effect.intensity() * 0.9, 0.0, effect.primaryColor(), flash * 0.6F);
        }
        curtain(canvas, radiusAt(p), p);
    }

    private void ring(FxCanvas canvas, double radius, float alpha) {
        double trail = Math.min(0.8, TRAIL / radius);
        if (ground == null || ground.isEmpty()) {
            canvas.hoop(Blend.BODY, origin(canvas), LEVEL, radius, trail, effect.primaryColor(), alpha * 0.6F);
            canvas.hoop(Blend.GLOW, origin(canvas), LEVEL, radius, trail, effect.secondaryColor(), alpha * 0.8F);
        } else {
            canvas.hoop(ground, Blend.BODY, radius, trail, effect.primaryColor(), alpha * 0.6F);
            canvas.hoop(ground, Blend.GLOW, radius, trail, effect.secondaryColor(), alpha * 0.8F);
        }
    }

    /** A low wall of light standing on the front of the wave. */
    private void curtain(FxCanvas canvas, double radius, float p) {
        double height = Math.min(1.3, 0.35 + 0.16 * effect.intensity()) * (1.0F - p * p);
        canvas.curtain(origin(canvas).add(0.0, 0.02, 0.0), radius, radius * 1.04, height, canvas.time() * 0.01,
                MathHelper.ceil(radius * 1.5), effect.primaryColor(), effect.secondaryColor(), (1.0F - p) * 0.55F);
    }
}
