package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.GroundPatch;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** Soot on the ground after a blast, with cracks that glow and slowly cool. */
final class ScorchFx extends Fx {
    private static final int LIFE_TICKS = 260;
    private static final float COOLING_TICKS = 90.0F;

    private final Vec3d center;
    private final double radius;
    private final int glow;
    private final double turn = FxStage.random().nextDouble() * Math.PI * 2.0;
    private GroundPatch ground;

    ScorchFx(Vec3d center, double radius, int glow) {
        this.center = center;
        this.radius = radius;
        this.glow = glow;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        // Looked up again now and then, so that soot does not hang in the air once its block is gone.
        if (age % 20 == 0) {
            ground = GroundPatch.find(world, center, radius, 1.6);
        }
        return age < LIFE_TICKS && !ground.isEmpty();
    }

    @Override
    protected void draw(FxCanvas canvas) {
        if (ground == null) {
            return;
        }
        float t = age(canvas);
        float soot = Ease.smooth(0.0F, 3.0F, t) * (1.0F - Ease.smooth(LIFE_TICKS * 0.6F, LIFE_TICKS, t));
        float heat = 1.0F - Ease.smooth(0.0F, COOLING_TICKS, t);
        canvas.decal(ground, FxTexture.SCORCH, Blend.BODY, radius, turn, 0xFFFFFF, soot);
        canvas.decal(ground, FxTexture.CRACKS, Blend.GLOW, radius * 0.9, turn, Ease.mix(0xC0300A, glow, heat), heat);
        canvas.decal(ground, FxTexture.GLOW, Blend.GLOW, radius, 0.0, glow, heat * heat * 0.5F);
    }
}
