package com.wizardingcraft.client.network;

import com.wizardingcraft.client.render.CrowdRenderer;
import com.wizardingcraft.client.screen.KindlingScreen;
import com.wizardingcraft.client.screen.PostScreen;
import com.wizardingcraft.client.screen.TravelChartScreen;
import com.wizardingcraft.client.state.ClientMatchState;
import com.wizardingcraft.client.state.ClientWizardState;
import com.wizardingcraft.client.state.TelescopeView;
import com.wizardingcraft.client.vfx.FloatingTexts;
import com.wizardingcraft.client.vfx.SpellVfxDirector;
import com.wizardingcraft.client.vfx.sky.SkyLook;
import com.wizardingcraft.network.payload.CrowdPayload;
import com.wizardingcraft.network.payload.FloatingTextPayload;
import com.wizardingcraft.network.payload.LookThroughPayload;
import com.wizardingcraft.network.payload.MatchHudPayload;
import com.wizardingcraft.network.payload.OpenKindlingPayload;
import com.wizardingcraft.network.payload.OpenPostPayload;
import com.wizardingcraft.network.payload.OpenTravelChartPayload;
import com.wizardingcraft.network.payload.SkyMoodPayload;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.network.payload.SyncWizardDataPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** The client's side of the server-to-client packets. Fabric runs these on the render thread. */
public final class ClientPayloadReceivers {
    private ClientPayloadReceivers() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(SyncWizardDataPayload.ID,
                (payload, context) -> ClientWizardState.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(SpellVfxPayload.ID,
                (payload, context) -> SpellVfxDirector.play(payload));
        ClientPlayNetworking.registerGlobalReceiver(FloatingTextPayload.ID,
                (payload, context) -> FloatingTexts.show(payload));
        ClientPlayNetworking.registerGlobalReceiver(MatchHudPayload.ID,
                (payload, context) -> ClientMatchState.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(CrowdPayload.ID,
                (payload, context) -> CrowdRenderer.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(OpenKindlingPayload.ID,
                (payload, context) -> context.client().setScreen(new KindlingScreen()));
        ClientPlayNetworking.registerGlobalReceiver(LookThroughPayload.ID,
                (payload, context) -> TelescopeView.open(payload));
        ClientPlayNetworking.registerGlobalReceiver(OpenTravelChartPayload.ID,
                (payload, context) -> context.client().setScreen(new TravelChartScreen(payload)));
        ClientPlayNetworking.registerGlobalReceiver(OpenPostPayload.ID,
                (payload, context) -> context.client().setScreen(new PostScreen(payload)));
        ClientPlayNetworking.registerGlobalReceiver(SkyMoodPayload.ID,
                (payload, context) -> SkyLook.hold(payload.mood()));
    }
}
