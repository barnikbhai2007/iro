package com.wizardingcraft.client;

import com.wizardingcraft.client.network.ClientPayloadReceivers;
import com.wizardingcraft.client.state.ClientMatchState;
import com.wizardingcraft.client.state.ClientWizardState;
import com.wizardingcraft.client.vfx.CameraShake;
import com.wizardingcraft.client.vfx.ScreenFlash;
import com.wizardingcraft.client.vfx.SpellVfxDirector;
import com.wizardingcraft.client.vfx.TransientLights;
import com.wizardingcraft.client.vfx.particle.GlowLayer;
import com.wizardingcraft.client.vfx.particle.SpellMoteParticle;
import com.wizardingcraft.particle.WizardParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;

/** Client entrypoint. */
public final class WizardingCraftClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPayloadReceivers.register();
        ParticleFactoryRegistry.getInstance().register(WizardParticles.SPELL_MOTE, SpellMoteParticle.Factory::new);
        WorldRenderEvents.LAST.register(GlowLayer::drawAll);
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
        SpellVfxDirector.tick(client.world);
        TransientLights.tick(client.world);
        CameraShake.tick();
        ScreenFlash.tick();
    }

    /** Drops everything learned from the last server, so none of it leaks into this one. */
    private static void reset() {
        ClientWizardState.reset();
        ClientMatchState.reset();
        SpellVfxDirector.reset();
        TransientLights.reset();
        CameraShake.reset();
        ScreenFlash.reset();
    }
}
