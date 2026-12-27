package com.wizardingcraft.network;

import com.wizardingcraft.broom.BroomCalling;
import com.wizardingcraft.broom.BroomPilotable;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.galeball.Reaching;
import com.wizardingcraft.network.payload.BroomControlPayload;
import com.wizardingcraft.network.payload.CallBroomPayload;
import com.wizardingcraft.network.payload.CastSpellPayload;
import com.wizardingcraft.network.payload.CrowdPayload;
import com.wizardingcraft.network.payload.FavoriteSpellPayload;
import com.wizardingcraft.network.payload.FloatingTextPayload;
import com.wizardingcraft.network.payload.LookThroughPayload;
import com.wizardingcraft.network.payload.MatchHudPayload;
import com.wizardingcraft.network.payload.OpenKindlingPayload;
import com.wizardingcraft.network.payload.OpenPostPayload;
import com.wizardingcraft.network.payload.OpenTravelChartPayload;
import com.wizardingcraft.network.payload.ReachPayload;
import com.wizardingcraft.network.payload.ReleaseSpellPayload;
import com.wizardingcraft.network.payload.ScrollSpellPayload;
import com.wizardingcraft.network.payload.SelectSpellPayload;
import com.wizardingcraft.network.payload.SendPostPayload;
import com.wizardingcraft.network.payload.SkyMoodPayload;
import com.wizardingcraft.network.payload.SortingChoicePayload;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.network.payload.SyncWizardDataPayload;
import com.wizardingcraft.network.payload.TidewellTravelPayload;
import com.wizardingcraft.post.PuffinPost;
import com.wizardingcraft.sorting.SortingService;
import com.wizardingcraft.spell.SpellCastService;
import com.wizardingcraft.travel.TidewellTravelService;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;

/**
 * Registers every packet, and the server's side of the client-to-server ones. The client's receivers
 * are in {@code ClientPayloadReceivers}.
 *
 * <p>Fabric runs these receivers on the server thread, so they may touch the world directly.
 */
public final class WizardingNetworking {
    private WizardingNetworking() {
    }

    /** Must run on both sides, or a client and server will not understand each other. */
    public static void registerPayloadTypes() {
        PayloadTypeRegistry<RegistryByteBuf> toServer = PayloadTypeRegistry.playC2S();
        toServer.register(CastSpellPayload.ID, CastSpellPayload.CODEC);
        toServer.register(ReleaseSpellPayload.ID, ReleaseSpellPayload.CODEC);
        toServer.register(ScrollSpellPayload.ID, ScrollSpellPayload.CODEC);
        toServer.register(SelectSpellPayload.ID, SelectSpellPayload.CODEC);
        toServer.register(FavoriteSpellPayload.ID, FavoriteSpellPayload.CODEC);
        toServer.register(BroomControlPayload.ID, BroomControlPayload.CODEC);
        toServer.register(CallBroomPayload.ID, CallBroomPayload.CODEC);
        toServer.register(ReachPayload.ID, ReachPayload.CODEC);
        toServer.register(SortingChoicePayload.ID, SortingChoicePayload.CODEC);
        toServer.register(TidewellTravelPayload.ID, TidewellTravelPayload.CODEC);
        toServer.register(SendPostPayload.ID, SendPostPayload.CODEC);

        PayloadTypeRegistry<RegistryByteBuf> toClient = PayloadTypeRegistry.playS2C();
        toClient.register(SyncWizardDataPayload.ID, SyncWizardDataPayload.CODEC);
        toClient.register(SpellVfxPayload.ID, SpellVfxPayload.CODEC);
        toClient.register(FloatingTextPayload.ID, FloatingTextPayload.CODEC);
        toClient.register(MatchHudPayload.ID, MatchHudPayload.CODEC);
        toClient.register(CrowdPayload.ID, CrowdPayload.CODEC);
        toClient.register(OpenKindlingPayload.ID, OpenKindlingPayload.CODEC);
        toClient.register(LookThroughPayload.ID, LookThroughPayload.CODEC);
        toClient.register(OpenTravelChartPayload.ID, OpenTravelChartPayload.CODEC);
        toClient.register(OpenPostPayload.ID, OpenPostPayload.CODEC);
        toClient.register(SkyMoodPayload.ID, SkyMoodPayload.CODEC);
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(CastSpellPayload.ID,
                (payload, context) -> SpellCastService.handlePress(context.player(), payload));
        ServerPlayNetworking.registerGlobalReceiver(ReleaseSpellPayload.ID,
                (payload, context) -> SpellCastService.handleRelease(context.player(), payload.aim()));
        ServerPlayNetworking.registerGlobalReceiver(ScrollSpellPayload.ID,
                (payload, context) -> SpellCastService.handleScroll(context.player(), payload.steps()));
        ServerPlayNetworking.registerGlobalReceiver(SelectSpellPayload.ID,
                (payload, context) -> WizardDataManager.selectSpell(context.player(), payload.spell()));
        ServerPlayNetworking.registerGlobalReceiver(FavoriteSpellPayload.ID,
                (payload, context) -> WizardDataManager.setFavorite(context.player(), payload.spell(), payload.favorite()));
        ServerPlayNetworking.registerGlobalReceiver(BroomControlPayload.ID, (payload, context) -> {
            if (context.player().getVehicle() instanceof BroomPilotable broom) {
                broom.acceptPilotInput(context.player(), payload.input());
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(CallBroomPayload.ID,
                (payload, context) -> BroomCalling.whistle(context.player()));
        ServerPlayNetworking.registerGlobalReceiver(ReachPayload.ID,
                (payload, context) -> Reaching.reach(context.player(), payload.entityId()));
        ServerPlayNetworking.registerGlobalReceiver(SortingChoicePayload.ID,
                (payload, context) -> SortingService.handleAnswers(context.player(), payload.answers()));
        ServerPlayNetworking.registerGlobalReceiver(TidewellTravelPayload.ID,
                (payload, context) -> TidewellTravelService.travel(context.player(), payload.destination()));
        ServerPlayNetworking.registerGlobalReceiver(SendPostPayload.ID,
                (payload, context) -> PuffinPost.send(context.player(), payload.puffin(), payload.destination()));
    }
}
