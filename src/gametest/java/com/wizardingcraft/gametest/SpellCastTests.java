package com.wizardingcraft.gametest;

import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.network.payload.CastSpellPayload;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.HeldSpells;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastService;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellEffects;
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

    static void cast(ServerPlayerEntity player, SpellDefinition spell) {
        SpellCastService.handlePress(player, new CastSpellPayload(spell.id(), player.getRotationVector()));
    }

    private static List<SpellCastContext> castsBy(ServerPlayerEntity player) {
        return TestWand.CASTS.stream().filter(cast -> cast.caster() == player).toList();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void castingCostsManaAndRestsTheSpell(TestContext context) {
        ServerPlayerEntity player = joinHolding(context, TestWand.WAND);
        cast(player, SpellCatalog.UNHAND);

        long now = player.getWorld().getTime();
        WizardData data = WizardDataManager.get(player);
        context.assertEquals(castsBy(player).size(), 1, "casts");
        context.assertEquals(data.mana(), 100.0F - 15.0F * 0.8F, "mana after a 15 mana spell with a 0.8x wand");
        context.assertEquals(data.cooldowns().get(SpellCatalog.UNHAND.id()).remaining(now), 20, "2 s cooldown with a 0.5x wand");

        cast(player, SpellCatalog.UNHAND);
        context.assertEquals(castsBy(player).size(), 1, "casts while the spell rests");
        cast(player, SpellCatalog.HEARTHROAR);
        context.assertEquals(castsBy(player).size(), 2, "casts after switching spell");
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void castsWithoutMeansAreRefused(TestContext context) {
        ServerPlayerEntity player = joinHolding(context, Items.STICK);
        cast(player, SpellCatalog.UNHAND);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(TestWand.WAND));
        cast(player, SpellCatalog.THRESHER);
        WizardDataManager.update(player, data -> data.withMana(11.9F));
        cast(player, SpellCatalog.UNHAND);
        context.assertEquals(castsBy(player).size(), 0, "casts with a stick, an unknown spell and too little mana");

        WizardDataManager.update(player, data -> data.withMana(12.0F));
        cast(player, SpellCatalog.UNHAND);
        context.assertEquals(castsBy(player).size(), 1, "casts with exactly enough mana");
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fizzledCastsAreFree(TestContext context) {
        ServerPlayerEntity player = joinHolding(context, TestWand.DUD_WAND);
        cast(player, SpellCatalog.LODECALL);
        context.assertEquals(castsBy(player).size(), 1, "casts");
        context.assertEquals(WizardDataManager.get(player), WizardData.createDefault(), "data after a fizzle");
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void manaComesBackAfterARest(TestContext context) {
        ServerPlayerEntity player = joinHolding(context, TestWand.WAND);
        cast(player, SpellCatalog.HEARTHROAR);
        float spent = WizardDataManager.get(player).mana();
        context.runAtTick(25, () -> context.assertEquals(WizardDataManager.get(player).mana(), spent, "mana 1.25 s after a cast"));
        context.runAtTick(50, () -> {
            float regained = WizardDataManager.get(player).mana() - spent;
            context.assertTrue(regained > 9.0F && regained < 14.0F, "regained " + regained + " mana in the second after the rest, not about 12");
            TestPlayers.leave(player);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aHeldSpellDrainsManaAndRestsOnceLetGo(TestContext context) {
        ServerPlayerEntity player = joinHolding(context, ModItems.WANDS.get(WandKind.DRIFTWOOD));
        cast(player, SpellCatalog.MIRRORWARD);
        context.assertEquals(WizardDataManager.get(player).mana(), 88.0F, "mana after raising the pane");
        context.runAtTick(20, () -> {
            float mana = WizardDataManager.get(player).mana();
            context.assertTrue(HeldSpells.isHolding(player), "the pane should still be up");
            context.assertTrue(mana < 83.0F && mana > 81.0F, "a second of holding left " + mana + " mana, not about 82");
            context.assertTrue(!isResting(player, SpellCatalog.MIRRORWARD), "the cooldown should not start before the key is let go");
            SpellCastService.handleRelease(player, player.getRotationVector());
            context.assertTrue(!HeldSpells.isHolding(player), "the pane should be gone");
            context.assertTrue(isResting(player, SpellCatalog.MIRRORWARD), "the cooldown should start when the key is let go");
            TestPlayers.leave(player);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void chargeIsLimitedByTheSpell(TestContext context) {
        ServerPlayerEntity player = joinHolding(context, ModItems.WANDS.get(WandKind.DRIFTWOOD));
        WizardDataManager.update(player, data -> data.withSpellsLearned(SpellCatalog.allIds()));
        cast(player, SpellCatalog.FOGSTEP);
        context.assertEquals(WizardDataManager.get(player).mana(), 100.0F, "mana while the spell gathers");
        context.runAtTick(60, () -> {
            context.assertTrue(HeldSpells.isHolding(player), "it should wait until it is let go");
            SpellCastService.handleRelease(player, player.getRotationVector());
            context.assertTrue(!HeldSpells.isHolding(player), "it should be over");
            TestPlayers.leave(player);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everySpellDoesWhatItsKindPromises(TestContext context) {
        for (SpellDefinition spell : SpellCatalog.all()) {
            SpellEffect effect = SpellEffects.of(spell);
            context.assertTrue(switch (spell.mode()) {
                case TAP -> effect instanceof SpellEffect.Tap;
                case CHANNEL -> effect instanceof SpellEffect.Channel;
                case CHARGE -> effect instanceof SpellEffect.Charge;
            }, spell.id() + " is cast in another way than its definition says");
        }
        context.complete();
    }

    static boolean isResting(ServerPlayerEntity player, SpellDefinition spell) {
        return WizardDataManager.get(player).isOnCooldown(spell.id(), player.getWorld().getTime());
    }
}
