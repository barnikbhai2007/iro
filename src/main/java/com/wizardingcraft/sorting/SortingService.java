package com.wizardingcraft.sorting;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.order.MagicOrder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Runs the Kindling Lantern ceremony on the server.
 *
 * <p>Answers only count while a ceremony is open for that player, so a client cannot change its
 * Order by sending answers unprompted.
 */
public final class SortingService {
    private static final Set<UUID> OPEN_CEREMONIES = new HashSet<>();

    private SortingService() {
    }

    public static void registerLifecycle() {
        // This event can fire on a network thread, so the change is handed to the server thread.
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                server.execute(() -> OPEN_CEREMONIES.remove(handler.getPlayer().getUuid())));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> OPEN_CEREMONIES.clear());
    }

    /** Lets a player answer once. Call this when the question screen opens for them. */
    public static void beginCeremony(ServerPlayerEntity player) {
        OPEN_CEREMONIES.add(player.getUuid());
    }

    public static void handleAnswers(ServerPlayerEntity player, List<Integer> answers) {
        if (!OPEN_CEREMONIES.contains(player.getUuid())) {
            return;
        }
        SortingQuiz.evaluate(answers).ifPresent(order -> {
            OPEN_CEREMONIES.remove(player.getUuid());
            joinOrder(player, order);
        });
    }

    /** Places a player in an Order and announces it to them. */
    public static void joinOrder(ServerPlayerEntity player, MagicOrder order) {
        WizardDataManager.update(player, data -> data.withOrder(order));

        player.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 70, 20));
        player.networkHandler.sendPacket(new SubtitleS2CPacket(
                Text.translatable("kindling.wizardingcraft.result").formatted(Formatting.GRAY)));
        player.networkHandler.sendPacket(new TitleS2CPacket(order.displayName()));
        player.playSoundToPlayer(SoundEvents.BLOCK_BELL_USE, SoundCategory.PLAYERS, 1.0F, 0.8F);
        player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0F, 1.2F);
    }
}
