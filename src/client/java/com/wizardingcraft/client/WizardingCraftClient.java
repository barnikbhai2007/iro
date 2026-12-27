package com.wizardingcraft.client;

import com.wizardingcraft.client.network.ClientPayloadReceivers;
import com.wizardingcraft.client.render.WizardRenderers;
import com.wizardingcraft.client.state.ClientMatchState;
import com.wizardingcraft.client.state.ClientWizardState;
import com.wizardingcraft.client.vfx.CameraShake;
import com.wizardingcraft.client.vfx.ScreenFlash;
import com.wizardingcraft.client.vfx.SpellVfxDirector;
import com.wizardingcraft.client.vfx.TransientLights;
import com.wizardingcraft.client.vfx.engine.Debris;
import com.wizardingcraft.client.vfx.engine.FxStage;
import net.fabricmc.api.ClientModInitializer;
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
        WorldRenderEvents.AFTER_ENTITIES.register(Debris::render);
        WorldRenderEvents.LAST.register(FxStage::render);
        HudRenderCallback.EVENT.register(ScreenFlash::render);
        ClientTickEvents.END_CLIENT_TICK.register(WizardingCraftClient::tick);
        // Not on DISCONNECT: that can fire on the network thread, and the game throws away every task
        // queued for the render thread as it leaves a world.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> reset());
    }

    private static void tick(MinecraftClient client) {
        if (client.world == null || client.isPaused()) {
            return;
        }
        ClientWizardState.tick();
        ClientMatchState.tick();
        FxStage.tick(client.world);
        SpellVfxDirector.tick();
        TransientLights.tick(client.world);
        CameraShake.tick();
        ScreenFlash.tick();
    }

    /** Drops everything learned from the last server, so none of it leaks into this one. */
    private static void reset() {
        ClientWizardState.reset();
        ClientMatchState.reset();
        FxStage.reset();
        SpellVfxDirector.reset();
        TransientLights.reset();
        CameraShake.reset();
        ScreenFlash.reset();
    }
}
