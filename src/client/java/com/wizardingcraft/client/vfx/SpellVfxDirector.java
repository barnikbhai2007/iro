package com.wizardingcraft.client.vfx;

import com.wizardingcraft.client.render.entity.CastingPose;
import com.wizardingcraft.client.vfx.effect.BandsFx;
import com.wizardingcraft.client.vfx.effect.BeamFx;
import com.wizardingcraft.client.vfx.effect.BoltFx;
import com.wizardingcraft.client.vfx.effect.BurstFx;
import com.wizardingcraft.client.vfx.effect.CastFx;
import com.wizardingcraft.client.vfx.effect.ClashFx;
import com.wizardingcraft.client.vfx.effect.DomeFx;
import com.wizardingcraft.client.vfx.effect.ExplosionFx;
import com.wizardingcraft.client.vfx.effect.FizzleFx;
import com.wizardingcraft.client.vfx.effect.FlameFanFx;
import com.wizardingcraft.client.vfx.effect.HelixFx;
import com.wizardingcraft.client.vfx.effect.PaneFx;
import com.wizardingcraft.client.vfx.effect.RuneCircleFx;
import com.wizardingcraft.client.vfx.effect.ShockwaveFx;
import com.wizardingcraft.client.vfx.effect.SparksFx;
import com.wizardingcraft.client.vfx.effect.SpellFx;
import com.wizardingcraft.client.vfx.effect.StarsFx;
import com.wizardingcraft.client.vfx.effect.TetherFx;
import com.wizardingcraft.client.vfx.effect.TollFx;
import com.wizardingcraft.client.vfx.effect.UnlatchFx;
import com.wizardingcraft.client.vfx.effect.WaterJetFx;
import com.wizardingcraft.client.vfx.effect.WickFx;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.entity.spell.SafeHarborEntity;
import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;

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
        raiseWand(effect);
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
            case CAST -> show(effect, new CastFx(effect));
            case FIZZLE -> show(effect, new FizzleFx(effect));
            case TOLL -> show(effect, new TollFx(effect));
            case STARS -> show(effect, new StarsFx(effect));
            case TETHER -> show(effect, new TetherFx(effect));
            case PANE -> show(effect, new PaneFx(effect));
            case WATER_JET -> show(effect, new WaterJetFx(effect));
            case UNLATCH -> show(effect, new UnlatchFx(effect));
            case BANDS -> show(effect, new BandsFx(effect));
            case WICK -> show(effect, new WickFx(effect));
            case SPARKS -> show(effect, new SparksFx(effect));
        }
    }

    /** Whoever sends magic out of their wand points it, for as long as that goes on. A mere light can hang down. */
    private static void raiseWand(SpellVfxPayload effect) {
        boolean fromWand = effect.origin().pin() == VfxPoint.Pin.WAND && effect.type() != VfxType.WICK;
        if (!fromWand && effect.type() != VfxType.PANE) {
            return;
        }
        if (effect.type() == VfxType.CAST) {
            CastingPose.echo(effect.origin().entityId());
        }
        if (effect.effectId() == 0) {
            CastingPose.raise(effect.origin().entityId(), effect.durationTicks());
        } else {
            CastingPose.hold(effect.origin().entityId(), effect.durationTicks());
        }
    }

    /** Some spells are entities, and their looks begin when those arrive. */
    public static void onEntityLoad(Entity entity, ClientWorld world) {
        if (entity instanceof SpellBoltEntity bolt) {
            FxStage.play(new BoltFx(bolt));
        } else if (entity instanceof SafeHarborEntity harbor) {
            FxStage.play(new DomeFx(harbor));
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
