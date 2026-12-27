package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.GroundPatch;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;

/** Breakwater: a thick rope of seawater that arcs through the air and bursts where it lands. */
public final class WaterJetFx extends SpellFx {
    /** Flight time of a jet that meets nothing, the same as on the server. */
    private static final float FULL_FLIGHT_TICKS = 14.0F;
    private static final int SIDES = 6;
    private static final int RINGS = 26;
    private static final int FOAM = 0xF2FBFF;

    private @Nullable GroundPatch puddle;

    public WaterJetFx(SpellVfxPayload effect) {
        super(effect);
    }

    private float flightTicks() {
        return Math.max(1.0F, FULL_FLIGHT_TICKS * effect.balance());
    }

    /** How far the front and the end of the water have come, 0 to 1. */
    private float front(float t) {
        return Ease.clamp(t / flightTicks());
    }

    private float back(float t) {
        float flowing = effect.durationTicks() - flightTicks();
        return Ease.clamp((t - flowing) / flightTicks());
    }

    private Vec3d along(Vec3d from, Vec3d to, double share) {
        return Paths.bent(from, from.lerp(to, 0.5).add(0.0, effect.intensity(), 0.0), to, share);
    }

    @Override
    protected void act(ClientWorld world) {
        Random random = FxStage.random();
        Vec3d from = origin();
        Vec3d to = target();
        float front = front(age);
        float back = back(age);
        Look drop = Look.of(Shape.DROPLET, Blend.BODY).colors(effect.secondaryColor(), effect.primaryColor()).size(0.09, 0.05)
                .gravity(0.05F).drag(0.96F).upright().life(10, 20);
        for (int i = FxStage.count(5); i > 0; i--) {
            double share = back + (front - back) * random.nextDouble();
            Vec3d flow = along(from, to, share + 0.02).subtract(along(from, to, share - 0.02)).normalize();
            drop.spawn(along(from, to, share), flow.multiply(0.25).add(FxStage.randomDirection().multiply(0.09)));
        }
        if (front >= 1.0F && back < 1.0F) {
            splash(world, to, from);
        }
    }

    private void splash(ClientWorld world, Vec3d at, Vec3d from) {
        if (puddle == null) {
            puddle = GroundPatch.find(world, at, 1.6, 0.8);
        }
        Vec3d back = from.subtract(at).normalize();
        Look drop = Look.of(Shape.DROPLET, Blend.BODY).colors(FOAM, effect.primaryColor()).size(0.12, 0.05)
                .gravity(0.055F).drag(0.96F).upright().life(12, 26).bounces();
        Look foam = new Look(FxTexture.SMOKE, Blend.BODY).colors(FOAM, effect.secondaryColor()).size(0.18, 0.55).alpha(0.75F).life(8, 15)
                .drag(0.86F).gravity(0.004F);
        for (int i = FxStage.count(9); i > 0; i--) {
            Vec3d out = FxStage.randomDirection();
            Vec3d away = new Vec3d(out.x * 0.17, 0.1 + Math.abs(out.y) * 0.2, out.z * 0.17).add(back.multiply(0.08));
            drop.spawn(at, away);
            if (i % 3 == 0) {
                foam.spawn(at, away.multiply(0.5));
            }
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        Vec3d from = origin(canvas);
        Vec3d to = target(canvas);
        float front = front(t);
        float back = back(t);
        int primary = effect.primaryColor();
        int secondary = effect.secondaryColor();
        if (front - back > 0.01F) {
            drawWater(canvas, from, to, back, front, t, primary, secondary);
        }
        if (back <= 0.0F) {
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, from, 0.3, 0.0, secondary, 0.7F);
        }
        float landed = t - flightTicks();
        if (puddle != null && !puddle.isEmpty() && landed > 0.0F) {
            float spread = Ease.clamp(landed / 9.0F);
            canvas.decal(puddle, FxTexture.RING, Blend.BODY, 0.4 + 1.1 * Ease.out(spread), 0.0, secondary, (1.0F - spread) * 0.9F);
            canvas.decal(puddle, FxTexture.CAUSTICS, Blend.GLOW, 1.3, 0.0, primary, (1.0F - spread) * 0.5F);
        }
    }

    /** A six-sided rope that swells and narrows as the water pulses through it. */
    private void drawWater(FxCanvas canvas, Vec3d from, Vec3d to, float back, float front, float t, int primary, int secondary) {
        Vec3d[] core = new Vec3d[RINGS + 1];
        Vec3d[][] skin = new Vec3d[RINGS + 1][SIDES];
        double length = from.distanceTo(to);
        for (int ring = 0; ring <= RINGS; ring++) {
            double share = MathHelper.lerp((double) ring / RINGS, back, front);
            core[ring] = along(from, to, share);
            Basis across = Basis.facing(along(from, to, share + 0.01).subtract(along(from, to, share - 0.01)));
            double pulse = 1.0 + 0.24 * Math.sin(share * length * 2.1 - t * 2.4) + 0.12 * Math.sin(share * length * 5.3 - t * 3.1);
            // Narrow where it leaves the wand, and rounded off at either end.
            double ends = Math.min(1.0, Math.min(ring, RINGS - ring) / 2.5);
            double radius = (0.07 + 0.2 * Math.min(1.0, share * 2.2)) * pulse * Math.sqrt(ends);
            for (int side = 0; side < SIDES; side++) {
                skin[ring][side] = core[ring].add(across.at(Math.PI * 2.0 * side / SIDES + share * length * 0.8 - t * 0.25, radius));
            }
        }
        for (int ring = 0; ring < RINGS; ring++) {
            for (int side = 0; side < SIDES; side++) {
                int next = (side + 1) % SIDES;
                int rgb = side % 3 == 0 ? secondary : side % 3 == 1 ? primary : Ease.mix(primary, secondary, 0.45F);
                canvas.facet(Blend.BODY, skin[ring][side], skin[ring][next], skin[ring + 1][next], skin[ring + 1][side], rgb, 0.8F);
            }
        }
        canvas.ribbon(FxTexture.WISP, Blend.GLOW, core, 0.3, Taper.ENDS, primary, secondary, 0.55F, -t * 0.25, 2.0);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, core, 0.1, Taper.ENDS, FOAM, FOAM, 0.6F, -t * 0.3, 1.5);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, core[RINGS], 0.4, 0.0, secondary, 0.6F);
    }
}
