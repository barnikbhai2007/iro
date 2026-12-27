package com.wizardingcraft.sorting;

import com.wizardingcraft.advancement.Deed;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.house.House;
import com.wizardingcraft.house.HousePerks;
import com.wizardingcraft.network.payload.OpenKindlingPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Runs the Kindling on the server. Answers only count while a ceremony is open. */
public final class SortingService {
    private static final int GOLD = 0xFFD24A;
    /** The flame that asks each player who is answering right now. */
    private static final Map<UUID, Vec3d> OPEN_CEREMONIES = new HashMap<>();

    private SortingService() {
    }

    public static void registerLifecycle() {
        // This event can fire on a network thread, so the change is handed to the server thread.
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                server.execute(() -> OPEN_CEREMONIES.remove(handler.getPlayer().getUuid())));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> OPEN_CEREMONIES.clear());
        KindlingCeremony.registerLifecycle();
    }

    /**
     * Opens the five questions for a player.
     *
     * @param flame where the lantern burns that asks them
     */
    public static void beginCeremony(ServerPlayerEntity player, Vec3d flame) {
        if (KindlingCeremony.isTaking(player)) {
            return;
        }
        OPEN_CEREMONIES.put(player.getUuid(), flame);
        if (ServerPlayNetworking.canSend(player, OpenKindlingPayload.ID)) {
            ServerPlayNetworking.send(player, new OpenKindlingPayload());
        }
        player.playSoundToPlayer(SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.PLAYERS, 0.8F, 0.7F);
        player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 1.0F, 0.6F);
    }

    /** Takes the answers of a player and lets the lantern think about them. */
    public static void handleAnswers(ServerPlayerEntity player, List<Integer> answers) {
        Vec3d flame = OPEN_CEREMONIES.get(player.getUuid());
        if (flame == null) {
            return;
        }
        SortingQuiz.evaluate(answers).ifPresent(house -> {
            OPEN_CEREMONIES.remove(player.getUuid());
            KindlingCeremony.begin(player, house, flame);
        });
    }

    /** Places a player in a House and announces it to them. */
    public static void joinHouse(ServerPlayerEntity player, House house) {
        WizardDataManager.update(player, data -> data.withHouse(house));
        HousePerks.refresh(player);
        Deed.KINDLED.by(player);

        player.networkHandler.sendPacket(new TitleFadeS2CPacket(6, 80, 24));
        player.networkHandler.sendPacket(new SubtitleS2CPacket(
                Text.translatable("kindling.wizardingcraft.result").formatted(Formatting.GRAY)));
        player.networkHandler.sendPacket(new TitleS2CPacket(house.displayName().withColor(GOLD)));
        player.sendMessage(Text.translatable("house.wizardingcraft." + house.asString() + ".perk").withColor(house.lightColor()));
        player.playSoundToPlayer(SoundEvents.BLOCK_BELL_USE, SoundCategory.PLAYERS, 1.0F, 0.8F);
        player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0F, 1.2F);
    }
}
