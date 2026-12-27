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

/** Tomfoolery: a party cracker the size of a barn door. Paper, stars and streamers in every colour. */
public final class ConfettiFx extends SpellFx {
    static final int[] COLORS = {0xFF5FAF, 0x3FE0BE, 0xFFD23F, 0x5AB4FF, 0xFF8A3D, 0xB07CFF, 0x8CE04A};
    private static final Shape[] PAPERS = {Shape.CHIP, Shape.CHIP, Shape.PETAL, Shape.STAR, Shape.CURL};
    private static final double TAU = Math.PI * 2.0;
    private static final double OPENING = Math.tan(Math.toRadians(34.0));
    private static final int SPAWN_TICKS = 3;
    private static final double PIECES = 34.0;

    private static final int STREAMERS = 9;
    private static final int STREAMER_POINTS = 22;
    /** A streamer covers its own length in this many ticks. */
    private static final double STREAMER_TICKS = 6.0;
    private static final double FALL = 0.012;

    private final long seed = FxStage.random().nextLong();

    public ConfettiFx(SpellVfxPayload effect) {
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
        for (int i = FxStage.count(PIECES); i > 0; i--) {
            int color = COLORS[random.nextInt(COLORS.length)];
            Vec3d way = ahead.add(across.at(random.nextDouble() * TAU, OPENING * Math.sqrt(random.nextDouble()))).normalize();
            Vec3d push = way.multiply(effect.intensity() * (0.03 + 0.085 * random.nextDouble())).add(0.0, 0.08, 0.0);
            Look.of(PAPERS[random.nextInt(PAPERS.length)], Blend.BODY).colors(color, color).size(0.09, 0.08).gravity(0.017F).drag(0.91F)
                    .life(28, 60).spin(0.45F).swirl(0.02F).bounces().lingers().spawn(from.add(way.multiply(0.4)), push);
            if (i % 4 == 0) {
                Look.spark(0xFFFFFF, color).life(8, 18).spawn(from, push.multiply(1.6));
            }
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        Vec3d from = origin(canvas);
        Vec3d ahead = target(canvas).subtract(from).normalize();
        Basis across = Basis.facing(ahead);
        float left = 1.0F - Ease.smooth(effect.durationTicks() * 0.6F, effect.durationTicks(), t);

        Random random = Random.create(seed);
        for (int streamer = 0; streamer < STREAMERS; streamer++) {
            int color = COLORS[streamer % COLORS.length];
            Vec3d way = ahead.add(across.at(streamer * TAU / STREAMERS + random.nextDouble(), OPENING * (0.3 + 0.6 * random.nextDouble()))).normalize();
            double speed = effect.intensity() * (0.09 + 0.05 * random.nextDouble());
            double wave = random.nextDouble() * TAU;
            Basis beside = Basis.facing(way);
            Vec3d[] path = new Vec3d[STREAMER_POINTS + 1];
            for (int i = 0; i <= STREAMER_POINTS; i++) {
                double since = Math.max(0.0, t - STREAMER_TICKS * (1.0 - (double) i / STREAMER_POINTS));
                // Paper is slowed down by the air at once and then drifts to the ground.
                double gone = speed * (1.0 - Math.pow(0.88, since)) / 0.12;
                path[i] = from.add(way.multiply(gone)).add(0.0, -FALL * since * since * 0.5, 0.0)
                        .add(beside.at(wave + i * 0.9 + t * 0.12, 0.13 * Math.min(1.0, since / 4.0)));
            }
            canvas.ribbon(FxTexture.PLAIN, Blend.BODY, path, 0.045, Taper.NONE, color, Ease.mix(color, 0xFFFFFF, 0.35F), left, 0.0, 1.0);
        }

        for (int ring = 0; ring < 2; ring++) {
            float since = Ease.clamp((t - ring * 2.0F) / 9.0F);
            if (since > 0.0F && since < 1.0F) {
                double gone = effect.intensity() * 0.7 * Ease.out(since);
                canvas.disc(FxTexture.RING, Blend.GLOW, from.add(ahead.multiply(gone)), ahead, 0.2 + gone * OPENING, ring * 2.0 + t * 0.1,
                        ring == 0 ? effect.primaryColor() : effect.secondaryColor(), (1.0F - since) * 0.8F);
            }
        }
        float flash = 1.0F - Ease.smooth(0.0F, 7.0F, t);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, from, 1.0, 0.0, effect.primaryColor(), flash * 0.9F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, from, 0.7, 0.4, effect.secondaryColor(), flash);
    }
}
