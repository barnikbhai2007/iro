package com.wizardingcraft.mana;

import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.registry.ModAttributes;
import com.wizardingcraft.spell.HeldSpells;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/** Refills mana once a player rests, and drains it while they hold a spell. */
public final class ManaEngine {
    /** Ticks without casting before mana starts to come back. */
    public static final int REST_TICKS = 30;
    private static final float TICKS_PER_SECOND = 20.0F;

    private ManaEngine() {
    }

    public static void registerLifecycle() {
        ServerTickEvents.END_SERVER_TICK.register(ManaEngine::tick);
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            float maxMana = (float) player.getAttributeValue(ModAttributes.MAX_MANA);
            if (WizardDataManager.get(player).maxMana() != maxMana) {
                WizardDataManager.update(player, data -> data.withMaxMana(maxMana));
            }
            WizardDataManager.letManaFlow(player, flowOf(player));
        }
    }

    public static ManaFlow flowOf(ServerPlayerEntity player) {
        float upkeep = HeldSpells.upkeepPerTick(player);
        if (upkeep > 0.0F) {
            return new ManaFlow(0, -upkeep);
        }
        WizardData data = WizardDataManager.get(player);
        long rested = player.getWorld().getTime() - data.lastCastAt();
        // A cast in the future means the world was rolled back. Nobody should have to wait that out.
        int delay = rested < 0 || rested >= REST_TICKS ? 0 : (int) (REST_TICKS - rested);
        return new ManaFlow(delay, (float) player.getAttributeValue(ModAttributes.MANA_REGENERATION) / TICKS_PER_SECOND);
    }
}
