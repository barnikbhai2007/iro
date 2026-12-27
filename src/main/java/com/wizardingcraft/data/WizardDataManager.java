package com.wizardingcraft.data;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.advancement.Deed;
import com.wizardingcraft.house.HousePointsState;
import com.wizardingcraft.mana.ManaEngine;
import com.wizardingcraft.mana.ManaFlow;
import com.wizardingcraft.network.payload.SyncWizardDataPayload;
import com.wizardingcraft.spell.SpellCatalog;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Reads and changes {@link WizardData} on the server and keeps each client's copy current.
 *
 * <p>Changes are sent at the end of the tick, so several changes in one tick cost one packet.
 */
public final class WizardDataManager {
    private static final Identifier AFTER_ATTACHMENT_COPY = WizardingCraft.id("after_attachment_copy");
    private static final Set<UUID> DIRTY = new HashSet<>();
    /** The mana flow each client was last told about, which it is acting out by itself. */
    private static final Map<UUID, Float> TOLD_FLOW = new HashMap<>();

    private WizardDataManager() {
    }

    public static void registerLifecycle() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.getPlayer()));

        // Fabric copies attachments to the new player in this same event, in the default phase. A
        // later phase guarantees the copy has happened, whatever order the mods were loaded in.
        ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_ATTACHMENT_COPY);
        ServerPlayerEvents.AFTER_RESPAWN.register(AFTER_ATTACHMENT_COPY,
                (oldPlayer, newPlayer, alive) -> onRespawn(newPlayer, alive));

        ServerTickEvents.END_SERVER_TICK.register(WizardDataManager::flush);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            DIRTY.clear();
            TOLD_FLOW.clear();
        });
    }

    public static WizardData get(PlayerEntity player) {
        return player.getAttachedOrCreate(WizardAttachments.WIZARD_DATA);
    }

    /** Applies a change and schedules a sync if anything is different. Returns the current data. */
    public static WizardData update(ServerPlayerEntity player, UnaryOperator<WizardData> change) {
        WizardData before = get(player);
        WizardData after = change.apply(before);
        if (!after.equals(before)) {
            player.setAttached(WizardAttachments.WIZARD_DATA, after);
            DIRTY.add(player.getUuid());
            if (after.knownSpells().size() > before.knownSpells().size() && after.knownSpells().containsAll(SpellCatalog.allIds())) {
                Deed.KNOWS_EVERY_SPELL.by(player);
            }
        }
        return after;
    }

    /**
     * Moves mana on by one tick. The client does the same sum, so it only hears about it when the flow
     * itself has changed.
     */
    public static void letManaFlow(ServerPlayerEntity player, ManaFlow flow) {
        WizardData data = get(player);
        float mana = flow.after(1.0F, data.mana(), data.maxMana());
        if (mana != data.mana()) {
            player.setAttached(WizardAttachments.WIZARD_DATA, data.withMana(mana));
        }
        if (TOLD_FLOW.getOrDefault(player.getUuid(), 0.0F) != flow.perTick()) {
            DIRTY.add(player.getUuid());
        }
    }

    /** Adds a spell to a player's favourites or takes it out. Only spells they know can be one. */
    public static void setFavorite(ServerPlayerEntity player, Identifier spell, boolean favorite) {
        update(player, data -> {
            List<Identifier> favorites = new ArrayList<>(data.favoriteSpells());
            favorites.remove(spell);
            if (favorite && data.knows(spell)) {
                favorites.add(spell);
            }
            return data.withFavoriteSpells(favorites);
        });
    }

    /** Selects a spell if the player knows it. Otherwise corrects the client that asked. */
    public static void selectSpell(ServerPlayerEntity player, Identifier spell) {
        if (get(player).knows(spell)) {
            update(player, data -> data.withSelectedSpell(spell));
        } else {
            DIRTY.add(player.getUuid());
        }
    }

    /** Schedules a sync for everyone, for shared values such as House points. */
    public static void markEveryoneDirty(MinecraftServer server) {
        server.getPlayerManager().getPlayerList().forEach(player -> DIRTY.add(player.getUuid()));
    }

    /** Sends a player's data now. Does nothing if their client does not have the mod. */
    public static void sync(ServerPlayerEntity player) {
        DIRTY.remove(player.getUuid());
        ManaFlow flow = ManaEngine.flowOf(player);
        TOLD_FLOW.put(player.getUuid(), flow.perTick());
        if (ServerPlayNetworking.canSend(player, SyncWizardDataPayload.ID)) {
            ServerPlayNetworking.send(player, SyncWizardDataPayload.of(
                    get(player), flow, HousePointsState.get(player.server).totals(), player.getWorld().getTime()));
        }
    }

    private static void onJoin(ServerPlayerEntity player) {
        update(player, WizardData::sanitized);
        sync(player);
    }

    private static void onRespawn(ServerPlayerEntity player, boolean alive) {
        if (!alive) {
            update(player, WizardData::refreshed);
        }
        sync(player);
    }

    private static void flush(MinecraftServer server) {
        if (DIRTY.isEmpty()) {
            return;
        }
        for (UUID id : Set.copyOf(DIRTY)) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(id);
            if (player != null) {
                sync(player);
            }
        }
        DIRTY.clear();
    }
}
