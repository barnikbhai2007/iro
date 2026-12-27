package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Squall: rings and streaks of wind that race out through a widening cone. */
public final class GustFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    /** How much wider the cone gets with every block. */
    private static final double OPENING = Math.tan(Math.toRadians(33.0));
    private static final int RINGS = 4;
    private static final float TICKS_BETWEEN_RINGS = 2.2F;
    private static final float RING_TICKS = 10.0F;
    private static final int STREAKS = 14;
    private static final int STREAK_POINTS = 16;
    private static final int SPAWN_TICKS = 4;

    private final double seed = FxStage.random().nextDouble() * TAU;

    public GustFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (age >= SPAWN_TICKS) {
            return;
        }
        Vec3d from = origin();
        Vec3d ahead = target().subtract(from).normalize();
        Basis across = Basis.facing(ahead);
        Random random = FxStage.random();
        double reach = effect.intensity();
        Look curl = Look.of(Shape.CURL, Blend.BODY).colors(0xFFFFFF, effect.primaryColor()).size(0.16, 0.34).drag(0.9F).life(9, 17).gravity(0.0F).spin(0.35F).alpha(0.9F);
        Look puff = Look.smoke(effect.primaryColor()).size(0.2, 0.95).drag(0.9F).life(12, 22).alpha(0.32F);
        Look leaf = Look.of(Shape.LEAF, Blend.BODY).colors(0x7FA05A, 0x9C8A4E).size(0.09, 0.08).drag(0.93F).life(18, 34).gravity(0.006F).spin(0.4F).swirl(0.03F).lit();
        for (int i = FxStage.count(13.0); i > 0; i--) {
            Vec3d way = ahead.add(across.at(random.nextDouble() * TAU, OPENING * Math.sqrt(random.nextDouble()))).normalize();
            Vec3d push = way.multiply(reach * (0.06 + 0.06 * random.nextDouble()));
            (i % 5 == 0 ? leaf : i % 2 == 0 ? curl : puff).spawn(from.add(way.multiply(0.3 + random.nextDouble())), push);
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        Vec3d from = origin(canvas);
        Vec3d ahead = target(canvas).subtract(from).normalize();
        Basis across = Basis.facing(ahead);
        double reach = effect.intensity();
        int primary = effect.primaryColor();
        int secondary = effect.secondaryColor();

        for (int ring = 0; ring < RINGS; ring++) {
            float since = (t - ring * TICKS_BETWEEN_RINGS) / RING_TICKS;
            if (since <= 0.0F || since >= 1.0F) {
                continue;
            }
            double gone = reach * Ease.out(since);
            double radius = 0.15 + gone * OPENING * 0.85;
            Vec3d middle = from.add(ahead.multiply(gone));
            float left = (1.0F - since) * Ease.smooth(0.0F, 0.12F, since);
            canvas.disc(FxTexture.RING, Blend.BODY, middle, ahead, radius, seed + ring + t * 0.08, secondary, left * 0.75F);
            canvas.disc(FxTexture.RING, Blend.GLOW, middle, ahead, radius * 1.02, seed - ring + t * 0.08, primary, left * 0.8F);
        }

        float head = 1.15F * Ease.out(t / 13.0F);
        float left = 1.0F - Ease.smooth(8.0F, 17.0F, t);
        for (int streak = 0; streak < STREAKS; streak++) {
            double own = streak * 0.618 % 1.0;
            double lead = head * (0.75 + 0.3 * own);
            double open = 0.15 + 0.85 * Math.sqrt(own);
            Vec3d[] path = new Vec3d[STREAK_POINTS + 1];
            for (int i = 0; i <= STREAK_POINTS; i++) {
                double share = Math.max(0.0, lead - 0.36 * (1.0 - (double) i / STREAK_POINTS));
                double gone = reach * share;
                path[i] = from.add(ahead.multiply(gone)).add(across.at(seed + streak * TAU / STREAKS + share * 1.9, gone * OPENING * open));
            }
            canvas.ribbon(FxTexture.WISP, Blend.BODY, path, 0.16, Taper.ENDS, primary, 0xFFFFFF, left * 0.8F, -t * 0.1, 2.0);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, path, 0.045, Taper.ENDS, secondary, 0xFFFFFF, left * 0.9F, 0.0, 2.0);
        }
        float flash = 1.0F - Ease.smooth(0.0F, 6.0F, t);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, from, 0.9, 0.0, primary, flash * 0.8F);
    }
}
