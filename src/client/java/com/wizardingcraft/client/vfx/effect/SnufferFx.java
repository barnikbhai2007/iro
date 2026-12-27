package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.GroundPatch;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.entity.creature.SnufferEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;

/** Cold light under the bell of a Snuffer, frost on the ground below it, and mist that crawls out from there. */
public final class SnufferFx extends Fx {
    private static final double FROST = 2.7;
    private static final int PATCH_TICKS = 5;
    private static final int COLD = 0x8FD8FF;
    private static final int PALE = 0xE4F6FF;
    private static final int SOOT = 0x3A4152;
    private static final double MOUTH = 1.45;

    private final SnufferEntity snuffer;
    private @Nullable GroundPatch ground;
    private float shown;
    private float previousShown;

    public SnufferFx(SnufferEntity snuffer) {
        this.snuffer = snuffer;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        previousShown = shown;
        boolean isGone = snuffer.isRemoved() || snuffer.isDead();
        shown += ((isGone ? 0.0F : 1.0F) - shown) * 0.12F;
        if (isGone && shown < 0.03F) {
            return false;
        }
        if (age % PATCH_TICKS == 0 && !isGone) {
            ground = GroundPatch.find(world, snuffer.getPos(), FROST, 6.0);
        }
        if (isGone) {
            return true;
        }
        Random random = FxStage.random();
        Vec3d gone = snuffer.getVelocity();
        if (age % 3 == 0 && FxStage.count(1.0) > 0) {
            Vec3d out = FxStage.randomDirection().multiply(1.0, 0.0, 1.0);
            Vec3d low = snuffer.getPos().add(out.multiply(0.5)).add(0.0, 0.15, 0.0);
            Look.smoke(0x9FB4C8).size(0.35, 1.3).alpha(0.3F).fadeIn(0.3F).life(26, 44).gravity(0.001F).spawn(low.subtract(gone), out.multiply(0.03));
        }
        if (age % 4 == 0 && FxStage.count(1.0) > 0) {
            // Warmth is drawn up into the bell from all around.
            Vec3d from = snuffer.getPos().add(FxStage.randomDirection().multiply(1.9)).add(0.0, 0.8, 0.0);
            Vec3d mouth = snuffer.getPos().add(0.0, MOUTH, 0.0);
            Look.of(random.nextInt(3) == 0 ? Shape.SNOWFLAKE : Shape.DOT, Blend.GLOW).colors(PALE, COLD).size(0.05, 0.02).fadeIn(0.3F).life(16, 18)
                    .spawn(from, mouth.subtract(from).multiply(1.0 / 17.0).add(gone));
        }
        return true;
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float tickDelta = canvas.tickDelta();
        float strength = previousShown + (shown - previousShown) * tickDelta;
        float time = age(canvas);
        float fed = snuffer.fed(tickDelta);
        if (ground != null && !ground.isEmpty()) {
            canvas.decal(ground, FxTexture.HOARFROST, Blend.BODY, FROST, 0.35, PALE, 0.75F * strength);
            canvas.decal(ground, FxTexture.SOFT, Blend.BODY, FROST * 0.8, 0.0, SOOT, 0.35F * strength);
        }
        Vec3d mouth = snuffer.getLerpedPos(tickDelta).add(0.0, MOUTH, 0.0);
        float breath = 0.85F + 0.15F * (float) Math.sin(time * 0.35) + 0.9F * fed;
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, mouth, 0.95 * breath, 0.0, COLD, 0.42F * strength);
        canvas.lightCone(mouth, mouth.add(0.0, -1.35, 0.0), 0.3, 1.15, COLD, 0.2F * strength * breath);
    }
}
