package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.GroundPatch;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** Hoarfrost that creeps over the ground, puts up a few crystals and melts away. */
public final class FrostFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    private static final float CREEP_TICKS = 9.0F;
    private static final float MELT_TICKS = 18.0F;
    private static final int CRYSTALS = 6;

    private final double turn = FxStage.random().nextDouble() * TAU;
    private GroundPatch ground;

    public FrostFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        double radius = effect.intensity();
        if (age % 10 == 0) {
            // Again and again, because water under it may turn into ice and back.
            ground = GroundPatch.find(world, origin(), radius + 0.2, 1.4);
        }
        if (age > 0) {
            return;
        }
        Look flake = Look.of(Shape.SNOWFLAKE, Blend.GLOW).colors(effect.secondaryColor(), effect.primaryColor()).size(0.12, 0.06).gravity(0.003F).drag(0.9F).life(18, 36);
        Look mist = Look.smoke(0xDDF5FF).size(0.2, 0.75).alpha(0.4F).life(16, 30).gravity(0.001F);
        for (int i = FxStage.count(5.0 * radius); i > 0; i--) {
            double angle = FxStage.random().nextDouble() * TAU;
            Vec3d out = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
            (i % 2 == 0 ? mist : flake).spawn(origin().add(out.multiply(radius * 0.3)).add(0.0, 0.1, 0.0), out.multiply(0.07 * radius).add(0.0, i % 2 == 0 ? 0.0 : 0.07, 0.0));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        if (ground == null || ground.isEmpty()) {
            return;
        }
        float t = age(canvas);
        float shown = presence(canvas, 1.5F, MELT_TICKS);
        double radius = effect.intensity() * (0.25 + 0.75 * Ease.out(t / CREEP_TICKS));
        float flash = 1.0F - Ease.smooth(0.0F, 12.0F, t);
        canvas.decal(ground, FxTexture.HOARFROST, Blend.BODY, radius, turn, 0xF2FCFF, shown * 0.9F);
        canvas.decal(ground, FxTexture.HOARFROST, Blend.GLOW, radius, turn, effect.primaryColor(), shown * (0.3F + 0.6F * flash));
        canvas.decal(ground, FxTexture.GLOW, Blend.GLOW, radius * 1.2, 0.0, effect.primaryColor(), shown * (0.15F + 0.5F * flash));
        double grown = Ease.outBack((t - 3.0F) / 6.0F) * Ease.smooth(0.0F, MELT_TICKS, ticksLeft() - canvas.tickDelta());
        if (grown <= 0.0) {
            return;
        }
        for (int i = 0; i < CRYSTALS; i++) {
            double angle = turn + i * 2.399;
            double away = effect.intensity() * (0.3 + 0.5 * (i * 0.618 % 1.0));
            Vec3d out = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
            Vec3d foot = ground.settle(origin(canvas).add(out.multiply(away)));
            if (foot != null) {
                double length = (0.11 + 0.1 * (i * 0.381 % 1.0)) * grown;
                Solids.crystal(canvas, Blend.BODY, foot, out.multiply(0.45).add(0.0, 1.0, 0.0).normalize(), length, length * 0.4, angle, 0xD5F3FF, 0.95F);
            }
        }
    }
}
