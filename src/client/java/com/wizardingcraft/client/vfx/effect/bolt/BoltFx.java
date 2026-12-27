package com.wizardingcraft.client.vfx.effect.bolt;

import com.wizardingcraft.client.vfx.WandTip;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxStage;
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
import java.util.Map;

/**
 * A bolt on its way, with light streaming off behind it. It follows the entity and outlives it for a moment,
 * so that the tail still arrives. What it looks like is up to the {@link BoltStyle} of its spell.
 */
public final class BoltFx extends Fx {
    private static final BoltStyle PLAIN = new WhipBolt();
    private static final Map<SpellDefinition, BoltStyle> STYLES = Map.of(
            SpellCatalog.UNHAND, PLAIN,
            SpellCatalog.BELLSTRIKE, new BellBolt(),
            SpellCatalog.STONESTILL, new RuneBolt(),
            SpellCatalog.SHORESHATTER, new EmberBolt(),
            SpellCatalog.RIMEBIND, new FrostBolt(),
            SpellCatalog.THRESHER, new CrescentBolt(),
            SpellCatalog.ECLIPSE_LANCE, new LanceBolt());

    /** The path starts between the caster's eyes, and this many ticks later the bolt has come over from the wand tip. */
    private static final float SETTLE_TICKS = 4.0F;
    private static final int SAMPLES = 24;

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

    /** Asked for every time, because the entity arrives a moment before it is told which spell it is. */
    private BoltStyle style() {
        return STYLES.getOrDefault(bolt.spell(), PLAIN);
    }

    int primary() {
        return bolt.spell().primaryColor();
    }

    int secondary() {
        return bolt.spell().secondaryColor();
    }

    float size() {
        return bolt.brilliance();
    }

    float tilt() {
        return bolt.tilt();
    }

    /** A number of its own, so that no two bolts turn alike. */
    float seed() {
        return seed;
    }

    /** Blocks per tick. */
    Vec3d flight() {
        return flight;
    }

    Vec3d ahead() {
        return flight.normalize();
    }

    boolean flies() {
        return landedAt < 0;
    }

    /** How many of these ticks it spent flying. */
    float flownBy(float time) {
        return flies() ? time : Math.min(time, landedAt);
    }

    @Override
    protected boolean tick(ClientWorld world) {
        if (!flies()) {
            track.add(track.getLast());
        } else if (bolt.landedAt() != null || bolt.isRemoved()) {
            track.add(bolt.landedAt() != null ? bolt.landedAt() : endOfFlight());
            landedAt = track.size() - 1;
            shed();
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
        return flies() || track.size() - 1 - landedAt < style().trailTicks();
    }

    private void shed() {
        int last = track.size() - 1;
        style().shed(this, at(last - 1), at(last));
    }

    /** The server took it away before it hit anything here, so it runs on to whatever is right ahead. */
    private Vec3d endOfFlight() {
        return bolt.age < 2 && flight.lengthSquared() < 1.0E-6
                ? bolt.getPos()
                : ProjectileUtil.getCollision(bolt, entity -> entity.canHit() && entity != bolt.getOwner()).getPos();
    }

    private float settled(float time) {
        // One that lands sooner has to be on its path sooner.
        return Ease.smooth(0.0F, flies() ? SETTLE_TICKS : Math.min(SETTLE_TICKS, landedAt), time);
    }

    /** Where it was drawn this many ticks after it set out. */
    Vec3d at(float time) {
        float inside = MathHelper.clamp(time, 0.0F, track.size() - 1.0F);
        int before = Math.min((int) inside, track.size() - 2);
        return track.get(before).lerp(track.get(before + 1), inside - before).add(fromTip.multiply(1.0 - settled(inside)));
    }

    @Override
    protected void draw(FxCanvas canvas) {
        if (track.size() < 2) {
            return;
        }
        BoltStyle style = style();
        float now = track.size() - 2 + canvas.tickDelta();
        float trailTicks = style.trailTicks();
        float strength = flies() ? 1.0F : 1.0F - Ease.clamp((now - landedAt) / trailTicks);
        if (strength <= 0.0F) {
            return;
        }
        Vec3d[] trail = new Vec3d[SAMPLES + 1];
        for (int i = 0; i <= SAMPLES; i++) {
            trail[i] = at(now - trailTicks * (1.0F - (float) i / SAMPLES));
        }
        style.draw(canvas, this, new BoltStyle.Frame(trail, now, strength));
    }
}
