package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.TransientLights;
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
import com.wizardingcraft.entity.galeball.ThunderheadEntity;
import com.wizardingcraft.entity.galeball.ThunderheadEntity.Mood;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.ArrayDeque;
import java.util.Deque;

/** The weather around a Thunderhead: mist behind it, lightning that crackles over it, and the warning before it strikes. */
public final class ThunderheadFx extends Fx {
    private static final int POINTS = 12;
    private static final int MIST = 0x4A5488;
    private static final int LIGHTNING = 0xFFE34A;
    private static final int PALE = 0xFFFBE0;
    private static final double BODY = 0.72;
    /** The warning ring starts this wide and closes in on the cloud. */
    private static final double WARNING = 3.4;
    private static final int ARC_STEPS = 6;
    private static final int ARC_LASTS = 2;

    private final ThunderheadEntity storm;
    private final Deque<Vec3d> path = new ArrayDeque<>();

    public ThunderheadFx(ThunderheadEntity storm) {
        this.storm = storm;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        if (storm.isRemoved()) {
            return false;
        }
        path.addLast(storm.middle());
        while (path.size() > POINTS) {
            path.removeFirst();
        }
        Mood mood = storm.mood();
        boolean isFast = mood == Mood.LUNGES || mood == Mood.BATTED;
        Random random = FxStage.random();
        Vec3d way = storm.getVelocity();
        Vec3d behind = storm.middle().subtract(way.multiply(1.0 + random.nextDouble()));
        if (isFast || age % 4 == 0) {
            Look.smoke(mood == Mood.BATTED ? Ease.mix(MIST, storm.color(), 0.5F) : MIST).size(0.4, 1.0).alpha(isFast ? 0.6F : 0.35F).life(16, 30)
                    .spawn(behind.add(FxStage.randomDirection().multiply(0.3)), way.multiply(0.15));
        }
        double sparks = switch (mood) {
            case RESTS -> 0.0;
            case STALKS -> 0.4;
            case RUMBLES -> 1.0 + 3.0 * anger(0.0F);
            case LUNGES, BATTED -> 3.0;
        };
        int color = storm.color();
        for (int i = FxStage.count(sparks + random.nextDouble() - 0.5); i > 0; i--) {
            (i % 2 == 0 ? Look.spark(PALE, color).gravity(0.02F) : Look.of(Shape.SPARKLE, Blend.GLOW).colors(PALE, color).size(0.14, 0.03).life(8, 18).twinkles())
                    .spawn(behind.add(FxStage.randomDirection().multiply(BODY)), way.multiply(0.3).add(FxStage.randomDirection().multiply(0.12)));
        }
        if (mood == Mood.RUMBLES && age % 4 == 0 || isFast && age % 3 == 0) {
            TransientLights.start(world, storm.middle(), 0.8F, 5);
        }
        return true;
    }

    /** How close it is to striking, from 0 to 1. */
    private float anger(float tickDelta) {
        return storm.mood() == Mood.RUMBLES ? Ease.clamp((storm.moodTicks() + tickDelta) / ThunderheadEntity.RUMBLE_TICKS) : 0.0F;
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float tickDelta = canvas.tickDelta();
        float time = age + tickDelta;
        Vec3d here = storm.getLerpedPos(tickDelta).add(0.0, storm.getHeight() / 2.0, 0.0);
        Mood mood = storm.mood();
        int color = storm.color();
        float anger = anger(tickDelta);
        int arcs = switch (mood) {
            case RESTS -> age % 34 < 4 ? 1 : 0;
            case STALKS -> age % 14 < 5 ? 1 : 0;
            case RUMBLES -> 1 + MathHelper.floor(4.0F * anger);
            case LUNGES, BATTED -> 3;
        };
        for (int arc = 0; arc < arcs; arc++) {
            crackle(canvas, here, color, arc, 1.0F + 0.4F * anger);
        }
        if (mood == Mood.RUMBLES) {
            warn(canvas, here, time, anger);
        } else if (mood == Mood.LUNGES || mood == Mood.BATTED) {
            trail(canvas, here, time, mood == Mood.BATTED ? color : LIGHTNING);
        }
    }

    /** One bolt from one side of the cloud to another, that jumps to a new place every other tick. */
    private void crackle(FxCanvas canvas, Vec3d here, int color, int arc, float size) {
        Random random = Random.create((long) storm.getId() * 7919L + age / ARC_LASTS * 31L + arc * 977L);
        Vec3d from = here.add(FxStage.randomDirection(random).multiply(BODY * size));
        Vec3d to = here.add(FxStage.randomDirection(random).multiply(BODY * size * 1.35));
        Vec3d[] bolt = Paths.jagged(random, from, to, 0.24);
        canvas.ribbon(FxTexture.PLAIN, Blend.BODY, bolt, 0.035, Taper.ENDS, color, PALE, 0.95F, 0.0, 1.0);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, bolt, 0.13, Taper.ENDS, color, color, 0.8F, 0.0, 1.0);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, to, 0.35, 0.0, color, 0.6F);
    }

    /** Rings that close in on it for the second in which one can still get away. */
    private static void warn(FxCanvas canvas, Vec3d here, float time, float anger) {
        Basis facing = Basis.facing(canvas.eye().subtract(here));
        for (int ring = 0; ring < 2; ring++) {
            float share = Ease.clamp(anger * 1.25F - ring * 0.25F);
            if (share <= 0.0F || share >= 1.0F) {
                continue;
            }
            double radius = MathHelper.lerp(share, WARNING, BODY);
            canvas.hoop(Blend.BODY, here, facing, radius, 0.16, LIGHTNING, share * 0.7F);
            canvas.hoop(Blend.GLOW, here, facing, radius, 0.3, 0xFFA51E, share * 0.8F);
        }
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, here, 1.4 + 1.1 * anger, 0.0, 0xFFA51E, 0.2F + 0.5F * anger * (0.7F + 0.3F * MathHelper.sin(time * 2.4F)), 0.6);
    }

    private void trail(FxCanvas canvas, Vec3d here, float time, int color) {
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, here, 1.8, 0.0, Ease.deep(color), 0.6F, 0.6);
        if (path.size() < 3) {
            return;
        }
        Vec3d[] line = path.toArray(Vec3d[]::new);
        line[line.length - 1] = here;
        canvas.ribbon(FxTexture.WISP, Blend.BODY, line, 0.7, Taper.TAIL, MIST, color, 0.8F, -time * 0.1, 3.0);
        canvas.ribbon(FxTexture.PLAIN, Blend.BODY, line, 0.16, Taper.TAIL, color, PALE, 0.9F, 0.0, 1.0);
        canvas.ribbon(FxTexture.WISP, Blend.GLOW, line, 0.9, Taper.TAIL, Ease.deep(color), Ease.deep(color), 0.5F, -time * 0.07, 4.0);
        Random random = Random.create((long) storm.getId() * 131L + age / ARC_LASTS);
        for (int i = 1; i < line.length; i += ARC_STEPS / 2) {
            Vec3d side = FxStage.randomDirection(random).multiply(0.7);
            Vec3d[] bolt = Paths.jagged(random, line[i], line[i].add(side), 0.2);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, bolt, 0.08, Taper.ENDS, color, PALE, 0.8F * i / line.length, 0.0, 1.0);
        }
    }
}
