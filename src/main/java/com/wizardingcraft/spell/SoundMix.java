package com.wizardingcraft.spell;

import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Several of the game's own sounds played as one, each at its own pitch, so that every spell has a voice of its own. */
public final class SoundMix {
    /** How far a pitch strays each time, so that the same spell never sounds like a recording. */
    private static final float STRAY = 0.04F;

    private record Layer(SoundEvent sound, float volume, float pitch) {
    }

    private final List<Layer> layers;

    private SoundMix(List<Layer> layers) {
        this.layers = List.copyOf(layers);
    }

    public static SoundMix of(SoundEvent sound, float volume, float pitch) {
        return new SoundMix(List.of(new Layer(sound, volume, pitch)));
    }

    public SoundMix and(SoundEvent sound, float volume, float pitch) {
        List<Layer> more = new ArrayList<>(layers);
        more.add(new Layer(sound, volume, pitch));
        return new SoundMix(more);
    }

    public void playAt(World world, Vec3d at) {
        playAt(world, at, 1.0F);
    }

    /** @param pitch multiplies the pitch of every layer */
    public void playAt(World world, Vec3d at, float pitch) {
        Random random = world.getRandom();
        for (Layer layer : layers) {
            float stray = 1.0F + (random.nextFloat() * 2.0F - 1.0F) * STRAY;
            world.playSound(null, at.x, at.y, at.z, layer.sound, SoundCategory.PLAYERS, layer.volume, layer.pitch * pitch * stray);
        }
    }

    public void playOn(Entity entity) {
        playAt(entity.getWorld(), entity.getEyePos());
    }
}
