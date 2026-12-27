package com.wizardingcraft.gametest;

import com.mojang.authlib.GameProfile;
import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.order.MagicOrder;
import com.wizardingcraft.spell.SpellCatalog;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.util.Optional;
import java.util.UUID;

public final class WizardDataTests implements FabricGameTest {
    private static WizardData giveProgress(ServerPlayerEntity player) {
        return WizardDataManager.update(player, data -> data
                .withOrder(MagicOrder.TIDE)
                .withSpellsLearned(SpellCatalog.allIds())
                .withSelectedSpell(SpellCatalog.THRESHER.id())
                .withMaxMana(150.0F)
                .withBoundBroom(Optional.of(UUID.randomUUID()))
                .withTidewell(UUID.randomUUID())
                .afterCast(SpellCatalog.THRESHER.id(), 70.0F, 100, player.getWorld().getTime()));
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void newPlayersStartWithDefaults(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        context.assertEquals(WizardDataManager.get(player), WizardData.createDefault(), "data on first join");
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void progressSurvivesDeath(TestContext context) {
        ServerPlayerEntity before = TestPlayers.join(context);
        WizardData earned = giveProgress(before);

        ServerPlayerEntity after = TestPlayers.dieAndRespawn(before);
        context.assertTrue(after != before, "respawning should create a new player entity");
        context.assertEquals(WizardDataManager.get(after), earned.refreshed(), "data after death");
        context.assertEquals(WizardDataManager.get(after).mana(), 150.0F, "mana after death");
        TestPlayers.leave(after);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void progressSurvivesRelogging(TestContext context) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "relogger");
        ServerPlayerEntity first = TestPlayers.join(context, profile);
        WizardData earned = giveProgress(first);
        TestPlayers.leave(first);

        ServerPlayerEntity second = TestPlayers.join(context, profile);
        context.assertEquals(WizardDataManager.get(second), earned, "data after relogging");
        TestPlayers.leave(second);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void onlyKnownSpellsCanBeSelected(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        WizardDataManager.selectSpell(player, SpellCatalog.HEARTHROAR.id());
        context.assertEquals(WizardDataManager.get(player).selectedSpell(), SpellCatalog.HEARTHROAR.id(), "selected spell");
        WizardDataManager.selectSpell(player, SpellCatalog.ECLIPSE_LANCE.id());
        context.assertEquals(WizardDataManager.get(player).selectedSpell(), SpellCatalog.HEARTHROAR.id(), "selected spell");
        TestPlayers.leave(player);
        context.complete();
    }
}
