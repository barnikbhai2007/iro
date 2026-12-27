package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** An effect the server asked for. It plays for a set time, or for as long as the server renews it. */
public abstract class SpellFx extends Fx {
    protected SpellVfxPayload effect;
    private final LivePoint origin;
    private final LivePoint target;
    private int endsAt;

    protected SpellFx(SpellVfxPayload effect) {
        this.effect = effect;
        this.origin = new LivePoint(effect.origin());
        this.target = new LivePoint(effect.target());
        this.endsAt = effect.durationTicks();
    }

    /** Keeps the age, so a beam that is renewed every few ticks spins on without jumping. */
    public final void renew(SpellVfxPayload newer) {
        effect = newer;
        origin.moveTo(newer.origin());
        target.moveTo(newer.target());
        endsAt = age + newer.durationTicks();
    }

    @Override
    protected final boolean tick(ClientWorld world) {
        origin.tick();
        target.tick();
        act(world);
        return age + 1 < endsAt && !(isLasting() && origin.isLost());
    }

    /** Lets it go out early. */
    protected final void endWithin(int ticks) {
        endsAt = Math.min(endsAt, age + ticks);
    }

    /** Moves things and throws off particles. Called every tick, the first time at age zero. */
    protected abstract void act(ClientWorld world);

    protected final int ticksLeft() {
        return endsAt - age;
    }

    /** Whether the server is keeping this going, so that it should not play through to its own end. */
    protected final boolean isLasting() {
        return effect.effectId() != 0;
    }

    protected final Vec3d origin(FxCanvas canvas) {
        return origin.at(canvas.tickDelta());
    }

    protected final Vec3d target(FxCanvas canvas) {
        return target.at(canvas.tickDelta());
    }

    protected final Vec3d origin() {
        return origin.at(1.0F);
    }

    protected final Vec3d target() {
        return target.at(1.0F);
    }

    /** Whoever the origin is pinned to, or null. */
    protected final @Nullable Entity originEntity() {
        return origin.entity();
    }

    /** 0 at the start and 1 at the end. */
    protected final float progress(FxCanvas canvas) {
        return Ease.clamp(age(canvas) / endsAt);
    }

    /** How strongly to draw: rises over the first ticks and falls over the last. */
    protected final float presence(FxCanvas canvas, float in, float out) {
        float t = age(canvas);
        return Ease.smooth(0.0F, in, t) * Ease.smooth(0.0F, out, endsAt - t);
    }
}
