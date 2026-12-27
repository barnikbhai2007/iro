package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.TransientLights;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.house.House;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.Arrays;
import java.util.List;

/** The last rocket of a match. Its sparks fly to their places and stand there as the winners' animal, before they rain down. */
public final class EmblemFx extends RocketFx {
    private static final int LASTS = 150;
    private static final float GATHERS = 16.0F;
    private static final float FALLS_FROM = 112.0F;
    private static final double GRAVITY = 0.011;
    /** Share of the room between two dots that a dot fills. */
    private static final double FILLS = 0.4;

    private final List<EmblemPixels> dots;
    /** When each dot sets out and when it lets go, in ticks later than the first, and how it drifts then. */
    private final float[] later;
    private final Vec3d[] drift;
    private Vec3d right = new Vec3d(1.0, 0.0, 0.0);

    public EmblemFx(SpellVfxPayload effect) {
        super(effect);
        this.dots = EmblemPixels.of(Arrays.stream(House.values()).filter(house -> house.baseColor() == primary).findFirst().orElse(House.KILN));
        this.later = new float[dots.size()];
        this.drift = new Vec3d[dots.size()];
        Random random = FxStage.random();
        for (int i = 0; i < later.length; i++) {
            later[i] = random.nextFloat();
            drift[i] = FxStage.randomDirection().multiply(0.03 + 0.03 * random.nextDouble());
        }
    }

    @Override
    protected int lasts() {
        return LASTS;
    }

    @Override
    protected void burn(ClientWorld world, int since) {
        if (since % 14 == 0 && since < FALLS_FROM) {
            TransientLights.start(world, middle, 1.0F, 16);
        }
        if (since == 0) {
            for (int i = FxStage.count(60.0); i > 0; i--) {
                Look.spark(Ease.hot(primary), primary).size(0.12, 0.04).life(16, 34).stretch(3.0F).gravity(0.02F)
                        .spawn(middle, FxStage.randomDirection().multiply(size * (0.06 + 0.08 * FxStage.random().nextDouble())));
            }
        }
        if (dots.isEmpty() || since < GATHERS) {
            return;
        }
        Look glitter = Look.of(Shape.SPARKLE, Blend.GLOW).colors(0xFFFFFF, secondary).size(0.3, 0.06).life(12, 26).gravity(0.012F).twinkles();
        for (int i = FxStage.count(since > FALLS_FROM ? 6.0 : 3.0); i > 0; i--) {
            glitter.spawn(placeOf(FxStage.random().nextInt(dots.size()), since), new Vec3d(0.0, -0.05, 0.0));
        }
    }

    private Vec3d placeOf(int index, float since) {
        EmblemPixels dot = dots.get(index);
        float gathered = Ease.outBack(Ease.clamp((since - later[index] * 6.0F) / GATHERS));
        double wave = 0.02 * MathHelper.sin(since * 0.12F + (float) dot.right() * 3.0F);
        Vec3d place = middle.add(right.multiply(dot.right() * size * gathered)).add(0.0, (dot.up() + wave) * size * gathered, 0.0);
        float falling = Math.max(0.0F, since - FALLS_FROM - later[index] * 12.0F);
        return place.add(drift[index].multiply(falling)).add(0.0, -GRAVITY * falling * falling, 0.0);
    }

    @Override
    protected void drawOpen(FxCanvas canvas, float since) {
        drawFlash(canvas, since, primary);
        Vec3d toEye = canvas.eye().subtract(middle);
        if (toEye.horizontalLengthSquared() > 1.0) {
            // It turns to whoever looks at it, so that nobody has to read it from behind.
            right = new Vec3d(toEye.z, 0.0, -toEye.x).normalize();
        }
        double half = size / 16.0 * FILLS;
        float gone = Ease.smooth(FALLS_FROM + 14.0F, LASTS, since);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, middle, size * 1.7, 0.0, Ease.deep(primary), 0.3F * Ease.clamp(since / GATHERS) * (1.0F - gone));
        for (int i = 0; i < dots.size(); i++) {
            Vec3d at = placeOf(i, since);
            float shimmer = 0.88F + 0.12F * MathHelper.sin(since * 0.5F + later[i] * 40.0F);
            int color = dots.get(i).rgb();
            double shown = half * (1.0 - 0.6 * gone);
            Vec3d up = new Vec3d(0.0, shown, 0.0);
            canvas.quad(FxTexture.PLAIN, Blend.BODY, 0, at, right.multiply(shown), up, color, shimmer * (1.0F - gone));
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, shown * 2.6, 0.0, Ease.deep(color), 0.5F * shimmer * (1.0F - gone));
        }
    }
}
