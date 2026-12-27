package com.wizardingcraft.client.vfx.engine;

import net.minecraft.client.world.ClientWorld;

/** One running visual effect. Moves on every tick and is drawn every frame in between. */
public abstract class Fx {
    protected int age;
    private boolean alive = true;

    /** Called once per tick, before {@link #age} goes up. Returns false once the effect is over. */
    protected abstract boolean tick(ClientWorld world);

    protected abstract void draw(FxCanvas canvas);

    /** Ticks since the effect began, including the part of a tick that has passed this frame. */
    protected final float age(FxCanvas canvas) {
        return age + canvas.tickDelta();
    }

    public final boolean isAlive() {
        return alive;
    }

    final boolean advance(ClientWorld world) {
        alive = tick(world);
        age++;
        return alive;
    }

    final void stop() {
        alive = false;
    }
}
