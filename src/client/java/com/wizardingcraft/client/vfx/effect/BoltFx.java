package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.WandTip;
import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * A bolt on its way: a cut crystal with light streaming off behind it. It follows the entity and outlives
 * it for a moment, so that the tail still arrives.
 */
public final class BoltFx extends Fx {
    private static final double TAU = Math.PI * 2.0;
    /** The path starts between the caster's eyes, and this many ticks later the bolt has come over from the wand tip. */
    private static final float SETTLE_TICKS = 4.0F;
    private static final int SAMPLES = 24;
    private static final double RING_SPACING = 2.0;
    private static final float RING_TICKS = 9.0F;

    private final SpellBoltEntity bolt;
    /** Where it was after every tick. */
    private final List<Vec3d> track = new ArrayList<>();
    private final float seed = FxStage.random().nextFloat() * 10.0F;
    private Vec3d fromTip;
    private Vec3d flight;
    private int landedAt = -1;

    public BoltFx(SpellBoltEntity bolt) {
        this.bolt = bolt;
        this.flight = bolt.getVelocity();
        Entity caster = bolt.getOwner();
        this.fromTip = caster == null ? Vec3d.ZERO : WandTip.of(caster, 1.0F).subtract(bolt.getPos());
        this.track.add(bolt.getPos());
    }

    @Override
    protected boolean tick(ClientWorld world) {
        if (landedAt >= 0) {
            track.add(track.getLast());
        } else if (bolt.landedAt() != null || bolt.isRemoved()) {
            track.add(bolt.landedAt() != null ? bolt.landedAt() : endOfFlight());
            landedAt = track.size() - 1;
        } else {
            if (bolt.getVelocity().dotProduct(flight) < 0.0) {
                // A ward sent it back. Its old tail would point the wrong way.
                track.clear();
                track.add(bolt.getPos().subtract(bolt.getVelocity()));
                fromTip = Vec3d.ZERO;
            }
            flight = bolt.getVelocity();
            track.add(bolt.getPos());
            shed();
        }
        return landedAt < 0 || track.size() - 1 - landedAt < trailTicks();
    }

    /** The server took it away before it hit anything here, so it runs on to whatever is right ahead. */
    private Vec3d endOfFlight() {
        return bolt.age < 2 && flight.lengthSquared() < 1.0E-6
                ? bolt.getPos()
                : ProjectileUtil.getCollision(bolt, entity -> entity.canHit() && entity != bolt.getOwner()).getPos();
    }

    private void shed() {
        SpellDefinition spell = bolt.spell();
        Look spark = Look.spark(Ease.hot(spell.primaryColor()), spell.primaryColor()).gravity(0.02F).life(8, 18);
        Vec3d last = track.get(track.size() - 2);
        for (int i = FxStage.count(2.0 * bolt.brilliance()); i > 0; i--) {
            Vec3d from = last.lerp(track.getLast(), FxStage.random().nextDouble()).add(fromTip.multiply(1.0 - settled(track.size() - 1)));
            spark.spawn(from, flight.multiply(0.06).add(FxStage.randomDirection().multiply(0.05)));
        }
    }

    private float trailTicks() {
        return bolt.spell() == SpellCatalog.BELLSTRIKE ? 5.0F : 4.0F;
    }

    private float settled(float time) {
        // One that lands sooner has to be on its path sooner.
        return Ease.smooth(0.0F, landedAt < 0 ? SETTLE_TICKS : Math.min(SETTLE_TICKS, landedAt), time);
    }

    /** Where it was drawn this many ticks after it set out. */
    private Vec3d at(float time) {
        float inside = MathHelper.clamp(time, 0.0F, track.size() - 1.0F);
        int before = Math.min((int) inside, track.size() - 2);
        return track.get(before).lerp(track.get(before + 1), inside - before).add(fromTip.multiply(1.0 - settled(inside)));
    }

    @Override
    protected void draw(FxCanvas canvas) {
        if (track.size() < 2) {
            return;
        }
        SpellDefinition spell = bolt.spell();
        float now = track.size() - 2 + canvas.tickDelta();
        float trailTicks = trailTicks();
        Vec3d[] trail = new Vec3d[SAMPLES + 1];
        for (int i = 0; i <= SAMPLES; i++) {
            trail[i] = at(now - trailTicks * (1.0F - (float) i / SAMPLES));
        }
        float strength = landedAt < 0 ? 1.0F : 1.0F - Ease.clamp((now - landedAt) / trailTicks);
        if (strength <= 0.0F) {
            return;
        }
        Vec3d head = trail[SAMPLES];
        Vec3d ahead = flight.normalize();
        float size = bolt.brilliance();
        int primary = spell.primaryColor();
        int secondary = spell.secondaryColor();

        if (spell == SpellCatalog.BELLSTRIKE) {
            drawTollingRings(canvas, now, size, primary, secondary);
            drawTail(canvas, trail, 0.2 * size, primary, secondary, strength);
        } else if (spell == SpellCatalog.STONESTILL) {
            drawCoils(canvas, trail, now, 0.24 * size, secondary, strength);
            drawTail(canvas, trail, 0.1 * size, primary, secondary, strength);
            if (landedAt < 0) {
                drawRuneBands(canvas, now, ahead, size, primary, secondary);
            }
        } else {
            drawWhip(canvas, trail, now, 0.3 * size, primary, secondary, strength);
            drawTail(canvas, trail, 0.12 * size, primary, secondary, strength);
        }
        if (landedAt < 0) {
            drawHead(canvas, head, ahead, now, size, primary, secondary);
        }
    }

    private static void drawTail(FxCanvas canvas, Vec3d[] trail, double halfWidth, int primary, int secondary, float strength) {
        canvas.ribbon(FxTexture.STRAND, Blend.BODY, trail, halfWidth * 1.3, Taper.TAIL, primary, primary, strength, 0.0, 2.0);
        canvas.ribbon(FxTexture.WISP, Blend.GLOW, trail, halfWidth * 2.4, Taper.TAIL, primary, primary, strength * 0.5F, -canvas.time() * 0.2, 3.0);
        canvas.ribbon(FxTexture.STRAND, Blend.GLOW, trail, halfWidth * 0.45, Taper.TAIL, primary, secondary, strength * 0.8F, 0.0, 2.0);
    }

    private void drawHead(FxCanvas canvas, Vec3d head, Vec3d ahead, float now, float size, int primary, int secondary) {
        double turn = now * 0.7 + seed;
        Solids.crystal(canvas, Blend.BODY, head, ahead, 0.3 * size, 0.13 * size, turn, Ease.mix(primary, 0xFFFFFF, 0.35F), 1.0F);
        Solids.crystal(canvas, Blend.GLOW, head, ahead, 0.38 * size, 0.18 * size, -turn, primary, 0.35F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, head, 0.62 * size, 0.0, primary, 0.85F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, head, 0.4 * size, now * 0.25, secondary, 0.9F);
    }

    /** Unhand: a loose rope's end that lashes about behind. */
    private void drawWhip(FxCanvas canvas, Vec3d[] trail, float now, double reach, int primary, int secondary, float strength) {
        Basis across = Basis.facing(flight);
        for (int strand = 0; strand < 2; strand++) {
            Vec3d[] rope = new Vec3d[trail.length];
            for (int i = 0; i < trail.length; i++) {
                double behind = 1.0 - (double) i / SAMPLES;
                double wave = Math.sin(behind * 11.0 + now * 1.9 + strand * Math.PI) * reach * Math.min(1.0, behind * 2.2);
                rope[i] = trail[i].add(across.at(seed + now * 0.25, wave));
            }
            canvas.ribbon(FxTexture.STRAND, Blend.BODY, rope, 0.055, Taper.TAIL, primary, secondary, strength, 0.0, 1.0);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, rope, 0.05, Taper.TAIL, primary, primary, strength * 0.7F, 0.0, 1.0);
        }
    }

    /** Bellstrike: rings of sound that hang in the air it passed through. */
    private void drawTollingRings(FxCanvas canvas, float now, float size, int primary, int secondary) {
        float apart = (float) (RING_SPACING / Math.max(0.1, flight.length()));
        float last = landedAt < 0 ? now : Math.min(now, landedAt);
        for (int ring = Math.max(1, MathHelper.ceil((now - RING_TICKS) / apart)); ring * apart < last; ring++) {
            float since = (now - ring * apart) / RING_TICKS;
            Vec3d along = at(ring * apart + 0.1F).subtract(at(ring * apart - 0.1F));
            double radius = (0.22 + 0.75 * Ease.out(since)) * size;
            float left = 1.0F - since;
            canvas.disc(FxTexture.RING, Blend.BODY, at(ring * apart), along, radius, ring, primary, left * 0.65F);
            canvas.disc(FxTexture.RING, Blend.GLOW, at(ring * apart), along, radius, ring, secondary, left * 0.9F);
        }
    }

    /** Stonestill: two strands that wind about the path. */
    private void drawCoils(FxCanvas canvas, Vec3d[] trail, float now, double radius, int rgb, float strength) {
        Basis across = Basis.facing(flight);
        for (int strand = 0; strand < 2; strand++) {
            Vec3d[] coil = new Vec3d[trail.length];
            for (int i = 0; i < trail.length; i++) {
                double behind = 1.0 - (double) i / SAMPLES;
                coil[i] = trail[i].add(across.at(strand * Math.PI + behind * TAU * 2.2 - now * 0.9, radius));
            }
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, coil, 0.05, Taper.TAIL, rgb, rgb, strength * 0.9F, 0.0, 1.0);
        }
    }

    private void drawRuneBands(FxCanvas canvas, float now, Vec3d ahead, float size, int primary, int secondary) {
        for (int band = 0; band < 3; band++) {
            Solids.runeBand(canvas, at(now - band * 0.14F), ahead, (0.34 - 0.07 * band) * size, 0.07 * size, 10, now * (band % 2 == 0 ? 0.3 : -0.4), 1.0F,
                    primary, 0.75F, secondary, 1.0F);
        }
    }
}
