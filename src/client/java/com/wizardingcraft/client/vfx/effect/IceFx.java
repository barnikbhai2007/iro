package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.render.entity.FrozenPoses;
import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Debris;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.block.Blocks;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Rimebind: a block of clear ice that shoots up around somebody, and flies apart when it lets go. */
public final class IceFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    private static final int SIDES = 6;
    private static final float GROW_TICKS = 5.0F;
    /** For this long before the end it creaks. */
    private static final float CRACK_TICKS = 16.0F;
    private static final int CRACKS = 7;
    private static final int SPIKES = 7;
    private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
    /** From the foot to the tip: share of the radius, and share of the height. */
    private static final double[][] SHAPE = {{0.92, 0.0}, {1.08, 0.16}, {1.0, 0.74}, {0.6, 0.97}, {0.0, 1.06}};

    private final double turn = FxStage.random().nextDouble() * TAU;
    private final long seed = FxStage.random().nextLong();
    /** The panes are darker than the edges. */
    private final int pane;
    private boolean isBroken;

    public IceFx(SpellVfxPayload effect) {
        super(effect);
        pane = Ease.deep(effect.primaryColor());
    }

    private double height() {
        return Math.max(0.5, effect.target().pos().y - effect.origin().pos().y) * 1.1 + 0.15;
    }

    private double radius() {
        return effect.intensity() * 1.1;
    }

    @Override
    protected void act(ClientWorld world) {
        Entity held = originEntity();
        boolean isOver = ticksLeft() <= 1 || held instanceof LivingEntity living && living.isDead();
        if (held != null && !isOver) {
            FrozenPoses.freeze(held);
        }
        if (isOver && !isBroken) {
            isBroken = true;
            FrozenPoses.thaw(effect.origin().entityId());
            shatter();
            endWithin(1);
            return;
        }
        Random random = FxStage.random();
        if (age % 3 == 0 && FxStage.count(1.0) > 0) {
            double angle = random.nextDouble() * TAU;
            Vec3d out = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
            Look.smoke(0xDDF5FF).size(0.16, 0.6).alpha(0.4F).life(20, 34).gravity(0.0015F)
                    .spawn(origin().add(out.multiply(radius())).add(0.0, height() * random.nextDouble() * 0.8, 0.0), out.multiply(0.02));
            Look.of(Shape.SNOWFLAKE, Blend.GLOW).colors(effect.secondaryColor(), effect.primaryColor()).size(0.09, 0.05).gravity(0.002F).life(16, 30)
                    .spawn(origin().add(out.multiply(radius() * 1.2)).add(0.0, height() * random.nextDouble(), 0.0), out.multiply(0.015));
        }
    }

    private void shatter() {
        Random random = FxStage.random();
        Look shard = Look.of(Shape.SHARD, Blend.BODY).colors(0xF2FCFF, effect.primaryColor()).size(0.14, 0.1).gravity(0.04F).life(16, 32).spin(0.4F).bounces().lingers();
        Look glint = Look.of(Shape.SPARKLE, Blend.GLOW).colors(0xFFFFFF, effect.primaryColor()).size(0.13, 0.03).gravity(0.012F).life(12, 26).twinkles();
        Look mist = Look.smoke(0xDDF5FF).size(0.3, 1.0).alpha(0.5F).life(16, 30);
        for (int i = FxStage.count(42.0); i > 0; i--) {
            double angle = random.nextDouble() * TAU;
            Vec3d out = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
            Vec3d spot = origin().add(out.multiply(radius() * 0.8)).add(0.0, height() * random.nextDouble(), 0.0);
            Vec3d push = out.multiply(0.08 + 0.16 * random.nextDouble()).add(0.0, 0.05 + 0.16 * random.nextDouble(), 0.0);
            (i % 6 == 0 ? mist : i % 2 == 0 ? shard : glint).spawn(spot, push);
            if (i % 5 == 0) {
                Debris.fling(Blocks.ICE.getDefaultState(), spot, push, 0.12F + 0.14F * random.nextFloat());
            }
        }
    }

    private static Vec3d corner(Vec3d foot, Basis around, double angle, double[] level, double radius, double height) {
        return foot.add(around.at(angle, level[0] * radius)).add(0.0, level[1] * height, 0.0);
    }

    @Override
    protected void draw(FxCanvas canvas) {
        if (isBroken) {
            return;
        }
        float t = age(canvas);
        float left = ticksLeft() - canvas.tickDelta();
        float cracked = 1.0F - Ease.clamp(left / CRACK_TICKS);
        double grown = Ease.outBack(t / GROW_TICKS);
        double shiver = cracked * 0.02 * Math.sin(t * 2.6);
        Vec3d foot = origin(canvas).add(shiver, 0.0, -shiver);
        double radius = radius() * (0.6 + 0.4 * grown);
        double height = height() * grown;
        double[][] profile = new double[SHAPE.length][];
        for (int level = 0; level < SHAPE.length; level++) {
            profile[level] = new double[] {SHAPE[level][0] * radius, SHAPE[level][1] * height};
        }
        Solids.lathe(canvas, Blend.BODY, foot, UP, profile, 1.0, SIDES, turn, pane, 0.42F);
        Solids.lathe(canvas, Blend.GLOW, foot, UP, profile, 1.0, SIDES, turn, effect.primaryColor(), 0.12F);

        Basis around = Basis.facing(UP);
        for (int side = 0; side < SIDES; side++) {
            double angle = turn + TAU * side / SIDES;
            for (int level = 1; level < SHAPE.length; level++) {
                Vec3d high = corner(foot, around, angle, SHAPE[level], radius, height);
                canvas.line(corner(foot, around, angle, SHAPE[level - 1], radius, height), high, 0.016, effect.secondaryColor(), 0.8F);
                if (level < SHAPE.length - 1) {
                    canvas.line(high, corner(foot, around, angle + TAU / SIDES, SHAPE[level], radius, height), 0.012, effect.secondaryColor(), 0.55F);
                }
            }
            // A slanted glint on every other pane.
            if (side % 2 == 0) {
                Vec3d low = corner(foot, around, angle + 0.3, SHAPE[2], radius * 0.99, height * 0.75);
                Vec3d top = corner(foot, around, angle + 0.75, SHAPE[2], radius * 0.93, height * 1.15);
                canvas.line(low, top, 0.035, 0xFFFFFF, 0.5F);
            }
        }
        drawSpikes(canvas, foot, around, radius, grown);
        drawCracks(canvas, foot, around, radius, height, cracked);
        float glint = Math.max(0.0F, (float) Math.sin(t * 0.23)) * 0.9F;
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, corner(foot, around, turn + TAU * ((int) (t * 0.0366) % SIDES) / SIDES, SHAPE[2], radius, height), 0.3, 0.0, 0xFFFFFF, glint);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, foot.add(0.0, height * 0.5, 0.0), height * 0.95, 0.0, pane, 0.3F + 0.5F * (1.0F - Ease.smooth(0.0F, 8.0F, t)));
    }

    /** Smaller crystals around the foot, leaning outward. */
    private void drawSpikes(FxCanvas canvas, Vec3d foot, Basis around, double radius, double grown) {
        for (int i = 0; i < SPIKES; i++) {
            double angle = turn + i * TAU / SPIKES + 0.4;
            double length = (0.16 + 0.14 * (i * 0.618 % 1.0)) * (0.7 + radius) * grown;
            Vec3d out = around.at(angle, 1.0);
            Vec3d axis = out.multiply(0.75).add(UP).normalize();
            Solids.crystal(canvas, Blend.BODY, foot.add(out.multiply(radius * 1.02)).add(0.0, 0.05, 0.0), axis, length, length * 0.42, angle,
                    i % 2 == 0 ? 0xE6F9FF : effect.primaryColor(), 0.9F);
        }
    }

    private void drawCracks(FxCanvas canvas, Vec3d foot, Basis around, double radius, double height, float cracked) {
        int shown = Math.round(CRACKS * cracked);
        for (int i = 0; i < shown; i++) {
            Random random = Random.create(seed + i);
            double angle = turn + TAU / SIDES * (random.nextInt(SIDES) + 0.5);
            // The middle of a pane lies closer in than its corners.
            double pane = radius * Math.cos(Math.PI / SIDES) * 1.01;
            Vec3d from = foot.add(around.at(angle - 0.4, pane * 1.08)).add(0.0, height * (0.15 + 0.5 * random.nextDouble()), 0.0);
            Vec3d to = foot.add(around.at(angle + 0.4, pane * 1.08)).add(0.0, height * (0.25 + 0.5 * random.nextDouble()), 0.0);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, Paths.jagged(random, from, to, 0.12), 0.035, Taper.ENDS, 0xFFFFFF, 0xFFFFFF, 0.9F, 0.0, 1.0);
        }
    }
}
