package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** Fogstep: black and white fog that folds in where somebody was, streams across and bursts open where they are now. */
public final class FogFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    private static final float FOLD_TICKS = 7.0F;
    private static final int OPEN_AT = 3;
    private static final float OPEN_TICKS = 13.0F;
    private static final int STRANDS = 6;
    private static final int STRAND_POINTS = 30;
    private static final int SPIRALS = 5;
    private static final int SPIRAL_POINTS = 14;

    private final double seed = FxStage.random().nextDouble() * TAU;

    public FogFx(SpellVfxPayload effect) {
        super(effect);
    }

    private Vec3d middleOf(Vec3d feet) {
        return feet.add(0.0, 0.9 * effect.intensity(), 0.0);
    }

    @Override
    protected void act(ClientWorld world) {
        double size = effect.intensity();
        if (age == 0) {
            Vec3d middle = middleOf(origin());
            for (int i = FxStage.count(26.0); i > 0; i--) {
                Vec3d out = FxStage.randomDirection().multiply(1.3 * size, 1.5 * size, 1.3 * size);
                smoke(i).size(0.42 * size, 0.1).life(6, 9).drag(1.0F).gravity(0.0F).alpha(0.8F).spawn(middle.add(out), out.multiply(-1.0 / 8.0));
            }
        }
        if (age == OPEN_AT) {
            Vec3d middle = middleOf(target());
            FxStage.play(new ShockwaveFx(SpellVfxPayload.builder(VfxType.SHOCKWAVE, target().add(0.0, 0.1, 0.0))
                    .colors(effect.primaryColor(), effect.primaryColor()).intensity((float) (2.4 * size)).ticks(10).build()));
            for (int i = FxStage.count(34.0); i > 0; i--) {
                Vec3d out = FxStage.randomDirection();
                smoke(i).size(0.24 * size, 0.85 * size).life(16, 32).drag(0.84F).alpha(0.75F)
                        .spawn(middle.add(out.multiply(0.25 * size)), out.multiply(0.12 + 0.2 * FxStage.random().nextDouble()));
            }
        }
        if (age <= OPEN_AT + 1) {
            // Puffs that are left hanging along the way.
            Vec3d from = middleOf(origin());
            Vec3d to = middleOf(target());
            for (int i = FxStage.count(7.0); i > 0; i--) {
                double share = (age + FxStage.random().nextDouble()) / (OPEN_AT + 2.0);
                smoke(i).size(0.16 * size, 0.5 * size).life(12, 24).alpha(0.55F)
                        .spawn(from.lerp(to, share).add(FxStage.randomDirection().multiply(0.35 * size)), to.subtract(from).normalize().multiply(0.05));
            }
        }
    }

    private Look smoke(int number) {
        return Look.smoke(number % 2 == 0 ? effect.primaryColor() : 0x14181F);
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        double size = effect.intensity();
        Vec3d from = middleOf(origin(canvas));
        Vec3d to = middleOf(target(canvas));
        int pale = effect.primaryColor();
        drawStream(canvas, from, to, t, size, pale);

        float folded = Ease.clamp(t / FOLD_TICKS);
        drawSpirals(canvas, from, size * 1.5 * (1.0 - folded * folded), t * 0.5, pale, 1.0F - folded * folded);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, from, 1.5 * size * (1.0 - folded), 0.0, pale, (1.0F - folded) * 0.8F);

        float opened = Ease.clamp((t - OPEN_AT) / OPEN_TICKS);
        if (opened > 0.0F) {
            drawSpirals(canvas, to, size * 1.7 * Ease.out(opened), -t * 0.22, pale, 1.0F - opened);
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, to, 2.2 * size * Ease.out(opened), 0.0, pale, (1.0F - opened) * (1.0F - opened) * 0.9F);
            canvas.sprite(FxTexture.RING, Blend.BODY, to, 1.9 * size * Ease.out(opened), seed, 0x14181F, (1.0F - opened) * 0.8F);
            canvas.sprite(FxTexture.RING, Blend.GLOW, to, 1.6 * size * Ease.out(opened), -seed, pale, (1.0F - opened) * 0.8F);
        }
    }

    /** Ribbons that race from one place to the other, twisting round each other. */
    private void drawStream(FxCanvas canvas, Vec3d from, Vec3d to, float t, double size, int pale) {
        double head = Ease.smooth(0.0F, 5.0F, t);
        double tail = Ease.smooth(3.0F, 14.0F, t);
        if (head - tail < 0.01 || from.squaredDistanceTo(to) < 0.05) {
            return;
        }
        Basis across = Basis.facing(to.subtract(from));
        double length = from.distanceTo(to);
        for (int strand = 0; strand < STRANDS; strand++) {
            Vec3d[] path = new Vec3d[STRAND_POINTS + 1];
            for (int i = 0; i <= STRAND_POINTS; i++) {
                double share = tail + (head - tail) * i / STRAND_POINTS;
                double reach = 0.5 * size * Math.sin(share * Math.PI) * (0.6 + 0.4 * Math.sin(share * 9.0 + strand));
                path[i] = from.lerp(to, share).add(across.at(seed + strand * TAU / STRANDS + share * length * 0.5, reach));
            }
            if (strand % 2 == 0) {
                canvas.ribbon(FxTexture.WISP, Blend.BODY, path, 0.26 * size, Taper.ENDS, 0x14181F, 0x14181F, 0.9F, -t * 0.1, 1.8);
            } else {
                canvas.ribbon(FxTexture.WISP, Blend.BODY, path, 0.2 * size, Taper.ENDS, 0xFFFFFF, pale, 0.9F, -t * 0.12, 1.8);
                canvas.ribbon(FxTexture.STRAND, Blend.GLOW, path, 0.045 * size, Taper.ENDS, 0xFFFFFF, pale, 0.8F, 0.0, 1.5);
            }
        }
    }

    /** Arms of fog that all start in the middle and wind outward, as far as {@code reach}. */
    private void drawSpirals(FxCanvas canvas, Vec3d middle, double reach, double turn, int pale, float alpha) {
        if (alpha <= 0.0F || reach <= 0.02) {
            return;
        }
        for (int arm = 0; arm < SPIRALS; arm++) {
            Basis plane = Basis.facing(new Vec3d(Math.cos(arm * 2.4) * 0.8, 1.0, Math.sin(arm * 2.4) * 0.8));
            Vec3d[] path = new Vec3d[SPIRAL_POINTS + 1];
            for (int i = 0; i <= SPIRAL_POINTS; i++) {
                double out = (double) i / SPIRAL_POINTS;
                path[i] = middle.add(plane.at(seed + arm * TAU / SPIRALS + turn + out * 2.6, reach * out));
            }
            int color = arm % 2 == 0 ? 0x14181F : pale;
            canvas.ribbon(FxTexture.WISP, Blend.BODY, path, 0.2 * effect.intensity(), Taper.ENDS, color, color, alpha * 0.95F, turn * 0.2, 1.4);
        }
    }
}
