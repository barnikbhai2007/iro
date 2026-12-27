package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The Straystar's two thin tails and its glint. Whoever comes close enough also sees it lose gold dust, and hears it
 * flutter.
 */
public final class StraystarFx extends Fx {
    private static final int POINTS = 11;
    private static final int GOLD = 0xFFC83C;
    private static final int PALE = 0xFFF6CE;
    private static final int AMBER = 0xFF9E1E;
    private static final double GLINT = 0.26;
    private static final double GLINT_PER_BLOCK = 0.007;
    private static final double TAILS_APART = 0.16;
    private static final int FLUTTER_EVERY = 3;
    private static final int CHIME_EVERY = 11;

    private final StraystarEntity star;
    private final Deque<Vec3d> path = new ArrayDeque<>();

    public StraystarFx(StraystarEntity star) {
        this.star = star;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        if (star.isRemoved()) {
            return false;
        }
        path.addLast(star.middle());
        while (path.size() > POINTS) {
            path.removeFirst();
        }
        double distance = MinecraftClient.getInstance().gameRenderer.getCamera().getPos().distanceTo(star.middle());
        float closeness = (float) (1.0 - distance / StraystarEntity.HEARING);
        if (closeness > 0.0F) {
            dust(closeness);
            flutter(world, closeness);
        }
        return true;
    }

    private void dust(float closeness) {
        Random random = FxStage.random();
        Vec3d way = star.getVelocity();
        Look glitter = Look.of(Shape.SPARKLE, Blend.GLOW).colors(PALE, GOLD).size(0.1, 0.02).gravity(0.004F).drag(0.88F).life(14, 30).twinkles();
        for (int i = FxStage.count(1.0 + 2.0 * closeness); i > 0; i--) {
            glitter.spawn(star.middle().subtract(way.multiply(1.0 + random.nextDouble())).add(FxStage.randomDirection().multiply(0.1)),
                    way.multiply(0.12).add(FxStage.randomDirection().multiply(0.02)));
        }
    }

    private void flutter(ClientWorld world, float closeness) {
        Random random = FxStage.random();
        if (age % FLUTTER_EVERY == 0) {
            play(world, SoundEvents.ENTITY_PARROT_FLY, 0.12F + 0.3F * closeness, 1.75F + 0.25F * random.nextFloat());
        }
        if (age % CHIME_EVERY == 0) {
            play(world, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.15F + 0.35F * closeness, 1.6F + 0.4F * random.nextFloat());
        }
    }

    private void play(ClientWorld world, SoundEvent sound, float volume, float pitch) {
        world.playSound(star.getX(), star.getY(), star.getZ(), sound, SoundCategory.PLAYERS, volume, pitch, false);
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float tickDelta = canvas.tickDelta();
        float time = age + tickDelta;
        Vec3d here = star.getLerpedPos(tickDelta).add(0.0, star.getHeight() / 2.0, 0.0);
        double size = GLINT + here.distanceTo(canvas.eye()) * GLINT_PER_BLOCK;
        float beat = 0.75F + 0.25F * MathHelper.sin(time * 0.9F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, here, size * 1.8, 0.0, AMBER, 0.55F * beat, 0.2);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, here, size * 1.7 * beat, time * 0.07, GOLD, 0.8F, 0.2);
        if (path.size() < 3) {
            return;
        }
        Vec3d[] middle = path.toArray(Vec3d[]::new);
        middle[middle.length - 1] = here;
        Basis across = Basis.facing(star.getVelocity());
        for (int side = 0; side < 2; side++) {
            Vec3d[] tail = new Vec3d[middle.length];
            for (int i = 0; i < middle.length; i++) {
                double back = 1.0 - (double) i / (middle.length - 1);
                double angle = side * Math.PI + time * 0.35 - back * 3.2;
                tail[i] = middle[i].add(across.at(angle, TAILS_APART * Ease.smooth(0.0F, 0.3F, (float) back)));
            }
            canvas.ribbon(FxTexture.PLAIN, Blend.BODY, tail, 0.03, Taper.TAIL, AMBER, GOLD, 0.85F, 0.0, 1.0);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, tail, 0.07, Taper.TAIL, AMBER, GOLD, 0.6F, 0.0, 1.0);
        }
    }
}
