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
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Arrays;

/** Driftgrasp: a braid of light from the wand to whatever hangs at its other end, in a slow swirl of its own. */
public final class TetherFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    private static final int STRANDS = 3;
    private static final double TWIST_PER_BLOCK = 1.5;
    private static final int ORBITS = 3;
    private static final int ORBIT_POINTS = 18;

    public TetherFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        double radius = effect.intensity();
        Look mote = Look.of(Shape.SPARKLE, Blend.GLOW).colors(effect.primaryColor(), effect.secondaryColor())
                .size(0.11, 0.03).gravity(-0.002F).drag(0.93F).life(14, 26).twinkles();
        for (int i = FxStage.count(2); i > 0; i--) {
            Vec3d out = FxStage.randomDirection();
            mote.spawn(target().add(out.multiply(radius)), new Vec3d(-out.z, 0.35, out.x).multiply(0.05));
        }
        // Dust that trickles off underneath, as if the thing had just been pulled out of the ground.
        if (FxStage.random().nextInt(3) == 0 && FxStage.count(1) > 0) {
            Vec3d out = FxStage.randomDirection();
            Look.of(Shape.DOT, Blend.GLOW).colors(effect.secondaryColor(), effect.secondaryColor()).size(0.05, 0.02).gravity(0.02F).life(12, 22)
                    .spawn(target().add(out.x * radius * 0.5, -radius * 0.7, out.z * radius * 0.5), Vec3d.ZERO);
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float presence = presence(canvas, 4.0F, 4.0F);
        Vec3d from = origin(canvas);
        Vec3d to = target(canvas);
        int primary = effect.primaryColor();
        int secondary = effect.secondaryColor();

        Vec3d[] line = line(canvas, from, to);
        // It grows out to the target when it is cast.
        float grown = Ease.out(t / 5.0F);
        double length = from.distanceTo(to);
        canvas.ribbon(FxTexture.WISP, Blend.GLOW, part(line, grown), 0.24, Taper.START, primary, secondary, presence * 0.6F, -t * 0.06, 2.5);
        for (int strand = 0; strand < STRANDS; strand++) {
            Vec3d[] braid = new Vec3d[line.length];
            for (int i = 0; i < line.length; i++) {
                double along = (double) i / (line.length - 1);
                Vec3d way = line[Math.min(i + 1, line.length - 1)].subtract(line[Math.max(i - 1, 0)]);
                double open = Math.min(1.0, along * 6.0) * Math.min(1.0, (1.0 - along) * 5.0);
                braid[i] = line[i].add(Basis.facing(way).at(strand * TAU / STRANDS + along * length * TWIST_PER_BLOCK - t * 0.35, 0.13 * open));
            }
            Vec3d[] shown = part(braid, grown);
            canvas.ribbon(FxTexture.STRAND, Blend.BODY, shown, 0.06, Taper.NONE, primary, secondary, presence * 0.75F, 0.0, 1.0);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, shown, 0.045, Taper.NONE, Ease.hot(primary), primary, presence, -t * 0.1, 1.0);
        }
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, from, 0.22, 0.0, primary, presence * 0.8F);
        drawSwirl(canvas, to, t, presence * grown, primary, secondary);
    }

    /** Leaves the wand where it points and bends round to the target, so that it sways when the caster turns. */
    private Vec3d[] line(FxCanvas canvas, Vec3d from, Vec3d to) {
        Entity caster = originEntity();
        double length = from.distanceTo(to);
        Vec3d aim = caster == null ? to.subtract(from).normalize() : caster.getRotationVec(canvas.tickDelta());
        Vec3d bend = from.add(aim.multiply(length * 0.55));
        int points = MathHelper.clamp(MathHelper.ceil(length * 3.0), 8, 48);
        Vec3d[] line = new Vec3d[points + 1];
        for (int i = 0; i <= points; i++) {
            line[i] = Paths.bent(from, bend, to, (double) i / points);
        }
        return line;
    }

    private static Vec3d[] part(Vec3d[] line, float share) {
        int points = Math.max(2, Math.round(line.length * share));
        return points >= line.length ? line : Arrays.copyOf(line, points);
    }

    private void drawSwirl(FxCanvas canvas, Vec3d middle, float t, float presence, int primary, int secondary) {
        double radius = effect.intensity() * 1.1;
        canvas.sprite(FxTexture.SOFT, Blend.GLOW, middle, radius * 2.1, 0.0, secondary, presence * 0.4F);
        for (int orbit = 0; orbit < ORBITS; orbit++) {
            double lean = orbit * TAU / ORBITS;
            Vec3d axis = new Vec3d(Math.cos(lean) * 0.55, 1.0, Math.sin(lean) * 0.55);
            Basis plane = Basis.facing(axis);
            double head = t * 0.22 + orbit * 1.7;
            Vec3d[] arc = new Vec3d[ORBIT_POINTS + 1];
            for (int i = 0; i <= ORBIT_POINTS; i++) {
                arc[i] = middle.add(plane.at(head - 2.2 * (1.0 - (double) i / ORBIT_POINTS), radius));
            }
            canvas.ribbon(FxTexture.STRAND, Blend.BODY, arc, 0.07, Taper.TAIL, primary, secondary, presence * 0.7F, 0.0, 1.0);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, arc, 0.06, Taper.TAIL, secondary, Ease.hot(primary), presence, 0.0, 1.0);
            canvas.sprite(FxTexture.FLARE, Blend.GLOW, arc[ORBIT_POINTS], 0.17, t * 0.1, primary, presence);
        }
    }
}
