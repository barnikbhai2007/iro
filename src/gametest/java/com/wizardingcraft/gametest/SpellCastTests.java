package com.wizardingcraft.gametest;

import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.network.payload.CastSpellPayload;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastService;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;

import java.util.List;

public final class SpellCastTests implements FabricGameTest {
    private static ServerPlayerEntity joinHolding(TestContext context, Item item) {
        ServerPlayerEntity player = TestPlayers.join(context);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(item));
        return player;
    }

    private static void cast(ServerPlayerEntity player, SpellDefinition spell, int chargeTicks) {
        SpellCastService.handleRequest(player, new CastSpellPayload(spell.id(), player.getRotationVector(), chargeTicks));
    }

    private static List<SpellCastContext> castsBy(ServerPlayerEntity player) {
        return TestWand.CASTS.stream().filter(cast -> cast.caster() == player).toList();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void castingCostsManaAndRestsTheSpell(TestContext context) {
        ServerPlayerEntity player = joinHolding(context, TestWand.WAND);
        cast(player, SpellCatalog.UNHAND, 0);

        long now = player.getWorld().getTime();
        WizardData data = WizardDataManager.get(player);
        context.assertEquals(castsBy(player).size(), 1, "casts");
        context.assertEquals(data.mana(), 100.0F - 15.0F * 0.8F, "mana after a 15 mana spell with a 0.8x wand");
        context.assertEquals(data.cooldowns().get(SpellCatalog.UNHAND.id()).remaining(now), 20, "2 s cooldown with a 0.5x wand");

        cast(player, SpellCatalog.UNHAND, 0);
        context.assertEquals(castsBy(player).size(), 1, "casts while the spell rests");
        cast(player, SpellCatalog.HEARTHROAR, 0);
        context.assertEquals(castsBy(player).size(), 2, "casts after switching spell");
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void castsWithoutMeansAreRefused(TestContext context) {
        ServerPlayerEntity player = joinHolding(context, Items.STICK);
        cast(player, SpellCatalog.UNHAND, 0);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(TestWand.WAND));
        cast(player, SpellCatalog.THRESHER, 0);
        WizardDataManager.update(player, data -> data.withMana(11.9F));
        cast(player, SpellCatalog.UNHAND, 0);
        context.assertEquals(castsBy(player).size(), 0, "casts with a stick, an unknown spell and too little mana");

        WizardDataManager.update(player, data -> data.withMana(12.0F));
        cast(player, SpellCatalog.UNHAND, 0);
        context.assertEquals(castsBy(player).size(), 1, "casts with exactly enough mana");
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fizzledCastsAreFree(TestContext context) {
        ServerPlayerEntity player = joinHolding(context, TestWand.DUD_WAND);
        cast(player, SpellCatalog.LODECALL, 0);
        context.assertEquals(castsBy(player).size(), 1, "casts");
        context.assertEquals(WizardDataManager.get(player), WizardData.createDefault(), "data after a fizzle");
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void chargeIsLimitedByTheSpell(TestContext context) {
        ServerPlayerEntity player = joinHolding(context, TestWand.WAND);
        WizardDataManager.update(player, data -> data.withSpellsLearned(SpellCatalog.allIds()));
        cast(player, SpellCatalog.FOGSTEP, 5_000);
        cast(player, SpellCatalog.UNHAND, 5_000);
        context.assertEquals(castsBy(player).get(0).chargeTicks(), 40, "Fogstep charge");
        context.assertEquals(castsBy(player).get(1).chargeTicks(), 0, "charge of a spell that has none");
        TestPlayers.leave(player);
        context.complete();
    }
}
