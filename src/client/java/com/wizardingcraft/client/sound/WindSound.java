package com.wizardingcraft.client.sound;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.client.input.BroomControls;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;

/** The wind around a flying broom: a rush that grows with its speed, or the whistle on top of that when it boosts. */
public final class WindSound extends MovingSoundInstance {
    private static final float RUSH_VOLUME = 0.62F;
    private static final float WHISTLE_VOLUME = 0.34F;
    private static final float EASE = 0.2F;
    private static final int QUIET_TICKS = 40;

    private final BroomEntity broom;
    private final boolean whistles;
    private int quiet;

    private WindSound(BroomEntity broom, boolean whistles) {
        super(SoundEvents.ITEM_ELYTRA_FLYING, SoundCategory.PLAYERS, SoundInstance.createRandom());
        this.broom = broom;
        this.whistles = whistles;
        repeat = true;
        repeatDelay = 0;
        volume = 0.001F;
        follow();
    }

    /** Both layers for one broom. They end by themselves once it has been still for a while. */
    public static WindSound[] around(BroomEntity broom) {
        return new WindSound[] {new WindSound(broom, false), new WindSound(broom, true)};
    }

    @Override
    public void tick() {
        follow();
        float speed = (float) Math.min(1.6, broom.speedShare());
        float wanted = whistles ? (broom.isBoosting() ? WHISTLE_VOLUME * Math.min(1.0F, speed) : 0.0F) : RUSH_VOLUME * Math.min(1.0F, speed * speed);
        // A broom that flies past is meant to be heard over one's own.
        if (BroomControls.broomOf(MinecraftClient.getInstance()) != broom) {
            wanted *= 1.6F;
        }
        volume += (wanted - volume) * EASE;
        pitch = whistles ? 1.85F + 0.12F * MathHelper.sin(broom.age * 0.21F) : 0.8F + 0.35F * speed;
        quiet = volume < 0.01F ? quiet + 1 : 0;
        if (broom.isRemoved() || quiet > QUIET_TICKS) {
            setDone();
        }
    }

    private void follow() {
        x = broom.getX();
        y = broom.getY() + 1.0;
        z = broom.getZ();
    }

    @Override
    public boolean shouldAlwaysPlay() {
        return true;
    }
}
