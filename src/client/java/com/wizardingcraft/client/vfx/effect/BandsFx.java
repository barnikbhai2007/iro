package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.render.entity.FrozenPoses;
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
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Stonestill: three bands of rune-carved stone that close around somebody and crumble when it wears off. */
public final class BandsFx extends SpellFx {
    private static final double[] HEIGHTS = {0.24, 0.52, 0.8};
    private static final double[] LEANS = {0.1, -0.07, 0.12};
    private static final int SIDES = 12;
    private static final float CLOSING_TICKS = 7.0F;
    private static final int CRUMBLE_TICKS = 5;
    private static final int STONE = 0x8D98A5;

    public BandsFx(SpellVfxPayload effect) {
        super(effect);
    }

    private double height() {
        return Math.max(0.5, effect.target().pos().y - effect.origin().pos().y);
    }

    @Override
    protected void act(ClientWorld world) {
        Entity held = originEntity();
        if (held != null) {
            if (held instanceof LivingEntity living && living.isDead()) {
                endWithin(CRUMBLE_TICKS);
            }
            if (ticksLeft() > 1) {
                FrozenPoses.freeze(held);
            }
        }
        if (ticksLeft() <= 1) {
            FrozenPoses.thaw(effect.origin().entityId());
        }
        if (age == (int) CLOSING_TICKS - 2 || ticksLeft() == CRUMBLE_TICKS) {
            chip(ticksLeft() == CRUMBLE_TICKS ? 26 : 9);
        }
    }

    private void chip(int amount) {
        Random random = FxStage.random();
        Look chip = Look.of(Shape.CHIP, Blend.BODY).colors(STONE, STONE).size(0.1, 0.06).gravity(0.045F).bounces().life(16, 34).spin(0.25F);
        Look spark = Look.spark(effect.secondaryColor(), effect.primaryColor()).life(8, 18);
        for (int i = FxStage.count(amount); i > 0; i--) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            Vec3d out = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
            Vec3d from = origin().add(out.multiply(effect.intensity())).add(0.0, height() * HEIGHTS[random.nextInt(HEIGHTS.length)], 0.0);
            (i % 3 == 0 ? spark : chip).spawn(from, out.multiply(0.05 + 0.05 * random.nextDouble()).add(0.0, 0.06, 0.0));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        Vec3d foot = origin(canvas);
        double height = height();
        float shown = Ease.smooth(0.0F, 3.0F, t);
        float left = ticksLeft() - canvas.tickDelta();
        float crumbled = 1.0F - Ease.clamp(left / CRUMBLE_TICKS);
        double halfHeight = Math.min(0.17, 0.07 + height * 0.05);
        // The runes flare as each band snaps shut and then breathe quietly.
        float breath = 0.6F + 0.15F * (float) Math.sin(t * 0.18);
        for (int band = 0; band < HEIGHTS.length; band++) {
            float closing = Ease.clamp((t - band * 1.2F) / CLOSING_TICKS);
            double radius = effect.intensity() * (1.0 + 1.5 * (1.0 - Ease.outBack(closing)));
            double turn = band * 0.9 + (band % 2 == 0 ? 1.0 : -1.0) * (3.0 * (1.0 - Ease.out(closing)) + t * 0.006);
            Vec3d axis = new Vec3d(LEANS[band], 1.0, LEANS[(band + 1) % LEANS.length]).normalize();
            float snap = 1.0F - Ease.smooth(0.0F, 9.0F, Math.max(0.0F, t - band * 1.2F - CLOSING_TICKS * 0.6F));
            float glow = closing <= 0.0F ? 0.0F : (breath + 0.4F * snap) * shown * (1.0F - crumbled);
            Vec3d middle = foot.add(0.0, height * HEIGHTS[band], 0.0);
            Solids.runeBand(canvas, middle, axis, radius, halfHeight, SIDES, turn, 1.0F - crumbled, STONE, closing <= 0.0F ? 0.0F : shown * 0.95F,
                    effect.secondaryColor(), glow);
            canvas.disc(FxTexture.GLOW, Blend.GLOW, middle, axis, radius * 1.7, 0.0, effect.primaryColor(), glow * 0.3F);
            if (snap > 0.0F && closing > 0.6F) {
                canvas.disc(FxTexture.RING, Blend.GLOW, middle, axis, radius * (1.1 + 0.8 * (1.0 - snap)), 0.0, effect.secondaryColor(), snap * 0.8F);
            }
        }
        // Lines from band to band, like the staves of a barrel.
        Basis around = Basis.facing(new Vec3d(0.0, 1.0, 0.0));
        float joined = Ease.smooth(8.0F, 14.0F, t) * (1.0F - crumbled) * 0.45F;
        for (int stave = 0; stave < 4; stave++) {
            Vec3d out = around.at(Math.PI / 2.0 * stave + 0.5, effect.intensity());
            canvas.line(foot.add(out).add(0.0, height * HEIGHTS[0], 0.0), foot.add(out).add(0.0, height * HEIGHTS[2], 0.0), 0.012, effect.secondaryColor(), joined);
        }
    }
}
