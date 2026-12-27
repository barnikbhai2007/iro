package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** Drops that spring from somewhere and fall to the ground. */
public final class DripsFx extends SpellFx {
    private static final double SPREAD = 0.25;

    public DripsFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (age > 0) {
            return;
        }
        Look drop = Look.of(Shape.DROPLET, Blend.BODY).colors(effect.primaryColor(), effect.secondaryColor()).size(0.085, 0.06).gravity(0.035F).drag(0.96F)
                .life(16, 28).upright().bounces().lingers();
        Look speck = Look.of(Shape.DOT, Blend.BODY).colors(effect.primaryColor(), effect.secondaryColor()).size(0.045, 0.03).gravity(0.03F).drag(0.95F)
                .life(12, 22).bounces().lingers();
        for (int i = FxStage.count(effect.intensity()); i > 0; i--) {
            Vec3d out = FxStage.randomDirection();
            (i % 3 == 0 ? speck : drop).spawn(origin().add(out.multiply(SPREAD)), new Vec3d(out.x * 0.07, 0.05 + 0.06 * Math.abs(out.y), out.z * 0.07));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        // The drops draw themselves.
    }
}
