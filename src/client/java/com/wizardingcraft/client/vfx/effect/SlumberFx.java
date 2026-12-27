package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** Three letters that drift up from a sleeper, each one bigger than the last. */
public final class SlumberFx extends SpellFx {
    private static final int LETTERS = 3;
    private static final int LETTER_TICKS = 9;

    public SlumberFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (age % LETTER_TICKS == 0 && age < LETTERS * LETTER_TICKS) {
            int letter = age / LETTER_TICKS;
            double size = 0.1 + 0.035 * letter;
            Look.of(Shape.ZED, Blend.BODY).colors(effect.primaryColor(), effect.secondaryColor()).size(size, size * 1.9).life(34, 38).gravity(-0.0004F).drag(0.985F)
                    .fadeIn(0.15F).upright().spawn(origin().add(0.12, 0.0, 0.0), new Vec3d(0.017, 0.03, 0.006));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, origin(canvas), 0.55, 0.0, Ease.deep(effect.secondaryColor()), presence(canvas, 8.0F, 8.0F) * 0.4F);
    }
}
