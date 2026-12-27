package com.wizardingcraft.client.vfx;

import com.wizardingcraft.client.vfx.effect.BeamFx;
import com.wizardingcraft.client.vfx.effect.BurstFx;
import com.wizardingcraft.client.vfx.effect.ClashFx;
import com.wizardingcraft.client.vfx.effect.ExplosionFx;
import com.wizardingcraft.client.vfx.effect.FlameFanFx;
import com.wizardingcraft.client.vfx.effect.HelixFx;
import com.wizardingcraft.client.vfx.effect.RuneCircleFx;
import com.wizardingcraft.client.vfx.effect.ShockwaveFx;
import com.wizardingcraft.client.vfx.effect.SpellFx;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;

import java.util.HashMap;
import java.util.Map;

/** Turns the effects the server asks for into moving pictures, light, shake and flashes. */
public final class SpellVfxDirector {
    /** Effects the server keeps going, by the number it gave them. */
    private static final Map<Integer, SpellFx> LASTING = new HashMap<>();

    private SpellVfxDirector() {
    }

    public static void play(SpellVfxPayload effect) {
        ClientWorld world = MinecraftClient.getInstance().world;
        if (world == null) {
            return;
        }
        switch (effect.type()) {
            case SHAKE -> CameraShake.start(effect.origin().pos(), effect.intensity(), effect.durationTicks());
            case FLASH -> ScreenFlash.start(effect.primaryColor(), effect.intensity(), effect.durationTicks());
            case LIGHT -> TransientLights.start(world, effect.origin().pos(), effect.intensity(), effect.durationTicks());
            case BEAM -> show(effect, new BeamFx(effect));
            case BURST -> show(effect, new BurstFx(effect));
            case EXPLOSION -> show(effect, new ExplosionFx(effect));
            case SHOCKWAVE -> show(effect, new ShockwaveFx(effect));
            case RUNE_CIRCLE -> show(effect, new RuneCircleFx(effect));
            case HELIX -> show(effect, new HelixFx(effect));
            case CLASH -> show(effect, new ClashFx(effect));
            case FLAME_FAN -> show(effect, new FlameFanFx(effect));
        }
    }

    private static void show(SpellVfxPayload effect, SpellFx fresh) {
        if (effect.effectId() != 0) {
            SpellFx running = LASTING.get(effect.effectId());
            if (running != null && running.isAlive() && running.getClass() == fresh.getClass()) {
                running.renew(effect);
                return;
            }
            LASTING.put(effect.effectId(), fresh);
        }
        FxStage.play(fresh);
    }

    public static void tick() {
        LASTING.values().removeIf(effect -> !effect.isAlive());
    }

    public static void reset() {
        LASTING.clear();
    }
}
