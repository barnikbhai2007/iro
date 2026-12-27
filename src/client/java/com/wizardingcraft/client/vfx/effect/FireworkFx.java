package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.TransientLights;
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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Fireworks in two colours. They open as a ball with a second one inside, as a ring around a core, or hang down like a willow. */
public final class FireworkFx extends RocketFx {
    private enum Flower {
        BALL, RING, WILLOW
    }

    private static final int LASTS = 46;
    private static final int OUTER = 54;
    private static final int INNER = 26;
    private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));
    /** Blocks that everything has fallen after t ticks, over t squared. */
    private static final double FALLS = 0.0034;

    private final Flower flower;
    private final Vec3d[] ways;
    private final int outer;
    private final float seed;

    public FireworkFx(SpellVfxPayload effect) {
        super(effect);
        Random random = FxStage.random();
        this.flower = Flower.values()[random.nextInt(Flower.values().length)];
        this.seed = random.nextFloat() * 100.0F;
        this.outer = Math.max(12, FxStage.count(OUTER));
        int inner = Math.max(8, FxStage.count(INNER));
        this.ways = new Vec3d[outer + inner];
        Basis tilt = Basis.facing(FxStage.randomDirection().add(0.0, 1.4, 0.0));
        for (int i = 0; i < outer; i++) {
            double reach = 0.9 + 0.2 * random.nextDouble();
            ways[i] = flower == Flower.RING ? tilt.at(Math.PI * 2.0 * i / outer, reach) : onBall(i, outer, random.nextDouble() * 0.3).multiply(reach);
        }
        for (int i = 0; i < inner; i++) {
            ways[outer + i] = onBall(i, inner, 0.0).multiply(0.45 + 0.1 * random.nextDouble());
        }
    }

    /** Points that are spread evenly over a ball. */
    private static Vec3d onBall(int index, int count, double shift) {
        double y = 1.0 - 2.0 * (index + 0.5) / count;
        double ring = Math.sqrt(1.0 - y * y);
        double angle = index * GOLDEN_ANGLE + shift;
        return new Vec3d(Math.cos(angle) * ring, y, Math.sin(angle) * ring);
    }

    @Override
    protected int lasts() {
        return LASTS;
    }

    private Vec3d placeOf(int ray, double since) {
        double speed = flower == Flower.WILLOW ? 8.0 : 6.0;
        double out = size * (1.0 - Math.exp(-Math.max(0.0, since) / speed));
        double fallen = FALLS * (flower == Flower.WILLOW ? 1.7 : 1.0) * since * since;
        return middle.add(ways[ray].multiply(out)).add(0.0, -fallen, 0.0);
    }

    @Override
    protected void burn(ClientWorld world, int since) {
        if (since == 0) {
            TransientLights.start(world, middle, 1.0F, 12);
            for (int i = FxStage.count(5.0); i > 0; i--) {
                Look.smoke(0x9A93AD).size(size * 0.12, size * 0.3).alpha(0.22F).life(30, 46).spawn(middle, FxStage.randomDirection().multiply(size * 0.03));
            }
        }
        if (since > 8 && since < LASTS - 6) {
            // The ends crackle.
            Look glitter = Look.of(Shape.SPARKLE, Blend.GLOW).colors(0xFFFFFF, secondary)
                    .size(0.26, 0.05).life(6, 16).gravity(0.006F).twinkles();
            for (int i = FxStage.count(3.0); i > 0; i--) {
                glitter.spawn(placeOf(FxStage.random().nextInt(ways.length), since), FxStage.randomDirection().multiply(0.03));
            }
        }
    }

    @Override
    protected void drawOpen(FxCanvas canvas, float since) {
        drawFlash(canvas, since, primary);
        float t = since / LASTS;
        double lag = flower == Flower.WILLOW ? 13.0 : 5.0;
        for (int ray = 0; ray < ways.length; ray++) {
            boolean isInner = ray >= outer;
            float dies = isInner ? 0.75F : 1.0F;
            float left = 1.0F - Ease.smooth(0.5F * dies, dies, t);
            if (left <= 0.0F) {
                continue;
            }
            float shimmer = t < 0.4F ? 1.0F : 0.6F + 0.4F * MathHelper.sin(since * 1.9F + ray * 2.7F + seed);
            int color = isInner ? secondary : flower == Flower.WILLOW ? Ease.mix(primary, secondary, 0.6F * Ease.smooth(0.15F, 0.6F, t)) : primary;
            Vec3d head = placeOf(ray, since);
            Vec3d tail = placeOf(ray, Math.max(0.0, since - lag));
            double width = size * 0.017 * (isInner ? 0.8 : 1.0);
            int bright = Ease.mix(Ease.hot(color), color, Ease.clamp(since / 5.0F));
            canvas.streak(FxTexture.PLAIN, Blend.BODY, tail, head, width * 0.8, bright, left);
            canvas.streak(FxTexture.SPARK, Blend.GLOW, tail, head, width * 2.4, Ease.deep(color), left * 0.35F);
            canvas.sprite(FxTexture.PLAIN, Blend.BODY, head, size * 0.02 * (0.6F + 0.4F * shimmer), Math.PI / 4.0 + ray, Ease.mix(color, 0xFFFFFF, 0.3F), left);
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, head, size * 0.07 * shimmer, 0.0, Ease.deep(color), left * shimmer * 0.7F);
        }
    }
}
