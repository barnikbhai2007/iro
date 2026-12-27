package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** The ripple of a Soundings Chart, as far as one can see it in the world. */
public final class SoundingFx extends Fx {
    private static final int TICKS = 26;
    private static final double REACH = 11.0;
    private static final Basis FLAT = Basis.facing(new Vec3d(0.0, 1.0, 0.0));

    private final Vec3d feet;
    private final int color;

    public SoundingFx(Vec3d feet, int color) {
        this.feet = feet.add(0.0, 0.12, 0.0);
        this.color = color;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        return age + 1 < TICKS;
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float share = Ease.clamp(age(canvas) / TICKS);
        for (int ring = 0; ring < 2; ring++) {
            float own = Ease.clamp(share * 1.25F - ring * 0.18F);
            canvas.hoop(Blend.GLOW, feet, FLAT, 0.4 + REACH * Ease.out(own), 0.5 - 0.2 * ring, color, (1.0F - own) * (0.55F - 0.2F * ring) * Ease.smooth(0.0F, 0.12F, own));
        }
    }
}
