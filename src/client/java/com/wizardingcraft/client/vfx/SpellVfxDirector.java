package com.wizardingcraft.client.vfx;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.client.hud.ClashHud;
import com.wizardingcraft.client.render.entity.CastingPose;
import com.wizardingcraft.client.vfx.effect.ArcFx;
import com.wizardingcraft.client.vfx.effect.AuraFx;
import com.wizardingcraft.client.vfx.effect.BandsFx;
import com.wizardingcraft.client.vfx.effect.BeamFx;
import com.wizardingcraft.client.vfx.effect.BrewCloudFx;
import com.wizardingcraft.client.vfx.effect.BroomFx;
import com.wizardingcraft.client.vfx.effect.BurstFx;
import com.wizardingcraft.client.vfx.effect.CastFx;
import com.wizardingcraft.client.vfx.effect.CinderFx;
import com.wizardingcraft.client.vfx.effect.ClashFx;
import com.wizardingcraft.client.vfx.effect.ConfettiFx;
import com.wizardingcraft.client.vfx.effect.DomeFx;
import com.wizardingcraft.client.vfx.effect.DripsFx;
import com.wizardingcraft.client.vfx.effect.EbbFx;
import com.wizardingcraft.client.vfx.effect.EclipseFx;
import com.wizardingcraft.client.vfx.effect.EmblemFx;
import com.wizardingcraft.client.vfx.effect.ExplosionFx;
import com.wizardingcraft.client.vfx.effect.FireworkFx;
import com.wizardingcraft.client.vfx.effect.FizzleFx;
import com.wizardingcraft.client.vfx.effect.FlameFanFx;
import com.wizardingcraft.client.vfx.effect.FogFx;
import com.wizardingcraft.client.vfx.effect.FrostFx;
import com.wizardingcraft.client.vfx.effect.GlimOrbFx;
import com.wizardingcraft.client.vfx.effect.GustFx;
import com.wizardingcraft.client.vfx.effect.HeartsFx;
import com.wizardingcraft.client.vfx.effect.HelixFx;
import com.wizardingcraft.client.vfx.effect.IceFx;
import com.wizardingcraft.client.vfx.effect.MistFx;
import com.wizardingcraft.client.vfx.effect.NetFx;
import com.wizardingcraft.client.vfx.effect.PaneFx;
import com.wizardingcraft.client.vfx.effect.PartyHatFx;
import com.wizardingcraft.client.vfx.effect.RippleFx;
import com.wizardingcraft.client.vfx.effect.RuneCircleFx;
import com.wizardingcraft.client.vfx.effect.ShockwaveFx;
import com.wizardingcraft.client.vfx.effect.SilhouetteFx;
import com.wizardingcraft.client.vfx.effect.SlumberFx;
import com.wizardingcraft.client.vfx.effect.SnufferFx;
import com.wizardingcraft.client.vfx.effect.SparksFx;
import com.wizardingcraft.client.vfx.effect.SpellFx;
import com.wizardingcraft.client.vfx.effect.StarsFx;
import com.wizardingcraft.client.vfx.effect.StraystarFx;
import com.wizardingcraft.client.vfx.effect.TetherFx;
import com.wizardingcraft.client.vfx.effect.ThunderheadFx;
import com.wizardingcraft.client.vfx.effect.TollFx;
import com.wizardingcraft.client.vfx.effect.UnlatchFx;
import com.wizardingcraft.client.vfx.effect.WaterJetFx;
import com.wizardingcraft.client.vfx.effect.WhaleFx;
import com.wizardingcraft.client.vfx.effect.WickFx;
import com.wizardingcraft.client.vfx.effect.bolt.BoltFx;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.entity.creature.SnufferEntity;
import com.wizardingcraft.entity.galeball.CinderEntity;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import com.wizardingcraft.entity.galeball.ThunderheadEntity;
import com.wizardingcraft.entity.spell.LanternWhaleEntity;
import com.wizardingcraft.entity.spell.SafeHarborEntity;
import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.HashMap;
import java.util.Map;

/** Turns the effects the server asks for into moving pictures, light, shake and flashes. */
public final class SpellVfxDirector {
    /** Effects the server keeps going, by the number it gave them. */
    private static final Map<Integer, SpellFx> LASTING = new HashMap<>();
    /** The orbs of those who carry a full Glimjar, by the number of the carrier. */
    private static final Map<Integer, GlimOrbFx> ORBS = new HashMap<>();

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
            case DIM -> ScreenGloom.start(effect.origin().pos(), effect.intensity(), effect.durationTicks());
            case LIGHT -> TransientLights.start(world, effect.origin().pos(), effect.intensity(), effect.durationTicks());
            case BEAM -> show(effect, new BeamFx(effect));
            case BURST -> show(effect, new BurstFx(effect));
            case EXPLOSION -> show(effect, new ExplosionFx(effect));
            case SHOCKWAVE -> show(effect, new ShockwaveFx(effect));
            case RUNE_CIRCLE -> show(effect, new RuneCircleFx(effect));
            case HELIX -> show(effect, new HelixFx(effect));
            case CLASH -> {
                ClashHud.accept(effect);
                show(effect, new ClashFx(effect));
            }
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
            case MIST -> show(effect, new MistFx(effect));
            case SILHOUETTE -> show(effect, new SilhouetteFx(effect));
            case FOG -> show(effect, new FogFx(effect));
            case ARC -> show(effect, new ArcFx(effect));
            case GUST -> show(effect, new GustFx(effect));
            case ICE -> show(effect, new IceFx(effect));
            case FROST -> show(effect, new FrostFx(effect));
            case HEARTS -> show(effect, new HeartsFx(effect));
            case CONFETTI -> show(effect, new ConfettiFx(effect));
            case PARTY_HAT -> show(effect, new PartyHatFx(effect));
            case DRIPS -> show(effect, new DripsFx(effect));
            case ECLIPSE -> show(effect, new EclipseFx(effect));
            case FIREWORK -> FxStage.play(new FireworkFx(effect));
            case EMBLEM -> FxStage.play(new EmblemFx(effect));
            case RIPPLE -> show(effect, new RippleFx(effect));
            case AURA -> show(effect, new AuraFx(effect));
            case SLUMBER -> show(effect, new SlumberFx(effect));
            case BREW_CLOUD -> show(effect, new BrewCloudFx(effect));
            case EBB -> show(effect, new EbbFx(effect));
            case NET -> show(effect, new NetFx(effect));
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
        if (effect.type() == VfxType.CLASH) {
            CastingPose.hold(effect.target().entityId(), effect.durationTicks());
        }
    }

    /** Some spells are entities, and so are the balls. Their looks begin when those arrive. */
    public static void onEntityLoad(Entity entity, ClientWorld world) {
        if (entity instanceof SpellBoltEntity bolt) {
            FxStage.play(new BoltFx(bolt));
        } else if (entity instanceof SafeHarborEntity harbor) {
            FxStage.play(new DomeFx(harbor));
        } else if (entity instanceof LanternWhaleEntity whale) {
            FxStage.play(new WhaleFx(whale));
        } else if (entity instanceof BroomEntity broom) {
            FxStage.play(new BroomFx(broom));
        } else if (entity instanceof CinderEntity cinder) {
            FxStage.play(new CinderFx(cinder));
        } else if (entity instanceof ThunderheadEntity storm) {
            FxStage.play(new ThunderheadFx(storm));
        } else if (entity instanceof StraystarEntity star) {
            FxStage.play(new StraystarFx(star));
        } else if (entity instanceof SnufferEntity snuffer) {
            FxStage.play(new SnufferFx(snuffer));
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

    public static void tick(ClientWorld world) {
        LASTING.values().removeIf(effect -> !effect.isAlive());
        ORBS.values().removeIf(orb -> !orb.isAlive() || orb.holder().isRemoved());
        for (PlayerEntity player : world.getPlayers()) {
            if (GlimOrbFx.isHeldBy(player) && !ORBS.containsKey(player.getId())) {
                GlimOrbFx orb = new GlimOrbFx(player);
                ORBS.put(player.getId(), orb);
                FxStage.play(orb);
            }
        }
    }

    public static void reset() {
        LASTING.clear();
        ORBS.clear();
    }
}
