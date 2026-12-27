package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** Eclipse Lance: a black sun with a rim of white gold, that swallows the light around it. */
public final class EclipseFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    private static final float GROW_TICKS = 6.0F;
    private static final float SHRINK_TICKS = 4.0F;
    private static final int RAYS = 18;
    private static final int NIGHT = 0x07040D;
    private static final int GOLD = 0xFFC861;
    private static final int INWARD_TICKS = 9;

    private final double seed = FxStage.random().nextDouble() * TAU;

    public EclipseFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (ticksLeft() < INWARD_TICKS / 2) {
            return;
        }
        double size = effect.intensity();
        Look dark = Look.smoke(effect.secondaryColor()).size(0.32 * size, 0.08 * size).alpha(0.8F).life(INWARD_TICKS - 2, INWARD_TICKS).drag(1.0F).gravity(0.0F).fadeIn(0.3F);
        Look gold = Look.spark(0xFFFFFF, GOLD).size(0.05 + 0.03 * size, 0.02).life(INWARD_TICKS - 2, INWARD_TICKS).drag(1.0F).gravity(0.0F);
        for (int i = FxStage.count(6.0); i > 0; i--) {
            Vec3d from = FxStage.randomDirection().multiply(size * (2.0 + 1.4 * FxStage.random().nextDouble()));
            (i % 2 == 0 ? dark : gold).spawn(origin().add(from), from.multiply(-0.9 / INWARD_TICKS));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        Vec3d middle = origin(canvas);
        float left = Ease.smooth(0.0F, SHRINK_TICKS, effect.durationTicks() - t);
        double size = effect.intensity() * Ease.outBack(t / GROW_TICKS) * (0.35 + 0.65 * left);
        if (size <= 0.0) {
            return;
        }
        float flicker = Ease.flicker(t * 1.6F, (float) seed);
        canvas.sprite(FxTexture.SOFT, Blend.BODY, middle, size * 3.4, 0.0, NIGHT, left * 0.75F);
        Solids.ball(canvas, Blend.BODY, middle, new Vec3d(0.25, 1.0, 0.15).normalize(), size, t * 0.1, NIGHT, 1.0F);

        Vec3d toEye = canvas.eye().subtract(middle);
        Basis facing = Basis.facing(toEye);
        // Glow always lands on top of the dark, so all of it keeps outside the rim.
        canvas.sprite(FxTexture.RING, Blend.GLOW, middle, size * 1.16, seed + t * 0.03, 0xFFFFFF, left);
        canvas.sprite(FxTexture.RING, Blend.GLOW, middle, size * 1.26 * flicker, -seed - t * 0.05, effect.primaryColor(), left * 0.9F);
        canvas.sprite(FxTexture.RING, Blend.GLOW, middle, size * 1.5 / flicker, seed * 2.0 + t * 0.02, GOLD, left * 0.55F);
        for (int ray = 0; ray < RAYS; ray++) {
            double angle = seed + ray * TAU / RAYS + 0.12 * Math.sin(t * 0.3 + ray);
            double length = 0.35 + 0.95 * Math.abs(Math.sin(t * 0.37 + ray * 2.1)) * (ray % 3 == 0 ? 1.5 : 0.7);
            canvas.streak(FxTexture.SPARK, Blend.GLOW, middle.add(facing.at(angle, size * (1.12 + length))), middle.add(facing.at(angle, size * 1.05)), size * 0.13, GOLD, left);
        }
    }
}
