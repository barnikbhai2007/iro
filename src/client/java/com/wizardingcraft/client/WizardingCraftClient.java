package com.wizardingcraft.client;

import com.wizardingcraft.client.clockwork.StairNoise;
import com.wizardingcraft.client.hud.ActiveSpellHud;
import com.wizardingcraft.client.hud.BallHud;
import com.wizardingcraft.client.hud.ClashHud;
import com.wizardingcraft.client.hud.MantleHud;
import com.wizardingcraft.client.hud.MatchHud;
import com.wizardingcraft.client.hud.SoundingsHud;
import com.wizardingcraft.client.hud.SpellWheelHud;
import com.wizardingcraft.client.input.BroomControls;
import com.wizardingcraft.client.input.SpellWheel;
import com.wizardingcraft.client.input.WandInput;
import com.wizardingcraft.client.input.WizardKeybinds;
import com.wizardingcraft.client.network.ClientPayloadReceivers;
import com.wizardingcraft.client.render.CrowdRenderer;
import com.wizardingcraft.client.render.ScreenSpace;
import com.wizardingcraft.client.render.WizardRenderers;
import com.wizardingcraft.client.render.entity.CastingPose;
import com.wizardingcraft.client.render.entity.FrozenPoses;
import com.wizardingcraft.client.state.BallWatch;
import com.wizardingcraft.client.state.BroomCamera;
import com.wizardingcraft.client.state.ClientMatchState;
import com.wizardingcraft.client.state.ClientWizardState;
import com.wizardingcraft.client.state.TelescopeView;
import com.wizardingcraft.client.vfx.AimGuide;
import com.wizardingcraft.client.vfx.CameraShake;
import com.wizardingcraft.client.vfx.FloatingTexts;
import com.wizardingcraft.client.vfx.LastLightSky;
import com.wizardingcraft.client.vfx.ScreenFlash;
import com.wizardingcraft.client.vfx.ScreenGloom;
import com.wizardingcraft.client.vfx.SpellVfxDirector;
import com.wizardingcraft.client.vfx.TransientLights;
import com.wizardingcraft.client.vfx.WandTip;
import com.wizardingcraft.client.vfx.engine.Debris;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.sky.SkyGlide;
import com.wizardingcraft.client.vfx.sky.SkyLook;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;

/** Client entrypoint. */
public final class WizardingCraftClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPayloadReceivers.register();
        WizardRenderers.register();
        WizardKeybinds.register();
        WandInput.register();
        WorldRenderEvents.BEFORE_ENTITIES.register(WandTip::beginEntities);
        WorldRenderEvents.AFTER_ENTITIES.register(WandTip::endEntities);
        WorldRenderEvents.AFTER_ENTITIES.register(Debris::render);
        WorldRenderEvents.AFTER_ENTITIES.register(CrowdRenderer::render);
        WorldRenderEvents.LAST.register(ScreenSpace::capture);
        WorldRenderEvents.LAST.register(AimGuide::prepare);
        WorldRenderEvents.LAST.register(FxStage::render);
        WorldRenderEvents.LAST.register(FloatingTexts::render);
        HudRenderCallback.EVENT.register(TelescopeView::render);
        HudRenderCallback.EVENT.register(ScreenGloom::render);
        HudRenderCallback.EVENT.register(ScreenFlash::render);
        HudRenderCallback.EVENT.register(MantleHud::render);
        HudRenderCallback.EVENT.register(BallHud::render);
        HudRenderCallback.EVENT.register(SoundingsHud::render);
        HudRenderCallback.EVENT.register(MatchHud::render);
        HudRenderCallback.EVENT.register(ActiveSpellHud::render);
        HudRenderCallback.EVENT.register(ClashHud::render);
        HudRenderCallback.EVENT.register(SpellWheelHud::render);
        ClientEntityEvents.ENTITY_LOAD.register(SpellVfxDirector::onEntityLoad);
        ClientTickEvents.START_CLIENT_TICK.register(SpellWheel::tick);
        ClientTickEvents.START_CLIENT_TICK.register(BroomControls::tick);
        ClientTickEvents.END_CLIENT_TICK.register(WizardingCraftClient::tick);
        // Not on DISCONNECT: that can fire on the network thread, and the game throws away every task
        // queued for the render thread as it leaves a world.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> reset());
    }

    private static void tick(MinecraftClient client) {
        if (client.world == null || client.isPaused()) {
            return;
        }
        WandInput.tick(client);
        ClientWizardState.tick();
        ClientMatchState.tick();
        BallWatch.tick(client);
        CrowdRenderer.tick(client.world);
        LastLightSky.tick();
        SkyGlide.tick(client.world);
        SkyLook.tick(client.world);
        MatchHud.tick();
        ActiveSpellHud.tick();
        ClashHud.tick();
        CastingPose.tick();
        BroomCamera.tick(client);
        TelescopeView.tick(client);
        StairNoise.tick(client);
        FxStage.tick(client.world);
        SpellVfxDirector.tick(client.world);
        MantleHud.tick(client);
        SoundingsHud.tick(client);
        TransientLights.tick(client.world);
        CameraShake.tick();
        ScreenFlash.tick();
        ScreenGloom.tick();
        FloatingTexts.tick();
    }

    /** Drops everything learned from the last server, so none of it leaks into this one. */
    private static void reset() {
        WandInput.reset();
        SpellWheel.reset();
        ClientWizardState.reset();
        ClientMatchState.reset();
        BallWatch.reset();
        CrowdRenderer.reset();
        LastLightSky.reset();
        SkyGlide.reset();
        SkyLook.reset();
        MatchHud.reset();
        ActiveSpellHud.reset();
        ClashHud.reset();
        CastingPose.reset();
        FrozenPoses.reset();
        BroomCamera.reset();
        TelescopeView.reset();
        WandTip.reset();
        FxStage.reset();
        SpellVfxDirector.reset();
        MantleHud.reset();
        SoundingsHud.reset();
        TransientLights.reset();
        CameraShake.reset();
        ScreenFlash.reset();
        ScreenGloom.reset();
        FloatingTexts.reset();
    }
}
