package com.wizardingcraft.gametest;

import com.wizardingcraft.entity.OldFigureheadEntity;
import com.wizardingcraft.entity.OldFigureheadEntity.Mode;
import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.clash.SpellClashes;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** The figurehead that wizards practise on. */
public final class OldFigureheadTests implements FabricGameTest {
    private static OldFigureheadEntity putUp(TestContext context, Mode mode) {
        OldFigureheadEntity figurehead = context.spawnEntity(ModEntities.OLD_FIGUREHEAD, Vec3d.ofBottomCenter(SpellRange.TARGET));
        figurehead.face(180.0F);
        figurehead.setMode(mode);
        return figurehead;
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void nothingHarmsTheFigurehead(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        OldFigureheadEntity figurehead = putUp(context, Mode.STILL);
        Vec3d place = figurehead.getPos();
        SpellRange.castAt(context, player, SpellCatalog.ECLIPSE_LANCE, SpellRange.chestOf(context, figurehead));
        context.runAtTick(16, () -> {
            context.assertEquals(figurehead.lanternColor(), SpellCatalog.ECLIPSE_LANCE.primaryColor(), "the colour of its lantern");
            SpellRange.castAt(context, player, SpellCatalog.BELLSTRIKE, SpellRange.chestOf(context, figurehead));
        });
        context.runAtTick(30, () -> {
            context.assertTrue(figurehead.isAlive(), "it should still be there");
            context.assertEquals(figurehead.getHealth(), figurehead.getMaxHealth(), "its health");
            context.assertTrue(figurehead.getPos().distanceTo(place) < 0.01, "it should not have been moved");
            context.assertEquals(figurehead.lanternColor(), SpellCatalog.BELLSTRIKE.primaryColor(), "the colour of its lantern");
            context.assertEquals(player.getHealth(), player.getMaxHealth(), "the player's health in this mode");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void itSendsBoltsBackWithoutHurting(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        OldFigureheadEntity figurehead = putUp(context, Mode.ANSWERS);
        boolean[] hasAnswered = new boolean[1];
        for (int tick = 10; tick < 28; tick++) {
            context.runAtTick(tick, () -> hasAnswered[0] |= !answersOf(context, figurehead).isEmpty());
        }
        SpellRange.castAt(context, player, SpellCatalog.UNHAND, SpellRange.chestOf(context, figurehead));
        context.runAtTick(32, () -> {
            context.assertTrue(hasAnswered[0], "it should have sent the bolt back");
            context.assertEquals(player.getHealth(), player.getMaxHealth(), "health after a practice bolt");
            context.assertTrue(!player.getMainHandStack().isEmpty(), "a practice bolt should leave the wand where it is");
            SpellRange.finish(context, player);
        });
    }

    private static List<SpellBoltEntity> answersOf(TestContext context, OldFigureheadEntity figurehead) {
        return context.getWorld().getEntitiesByClass(SpellBoltEntity.class, figurehead.getBoundingBox().expand(8.0),
                bolt -> bolt.getOwner() == figurehead && bolt.isPractice());
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 140)
    public void itDuelsWithoutHurting(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        OldFigureheadEntity figurehead = putUp(context, Mode.DUELS);
        SpellRange.castAt(context, player, SpellCatalog.STONESTILL, SpellRange.chestOf(context, figurehead));
        context.runAtTick(8, () -> {
            context.assertTrue(SpellClashes.isClashing(player) && SpellClashes.isClashing(figurehead), "the two bolts should have met");
            context.assertEquals(figurehead.lanternColor(), SpellCatalog.UNHAND.primaryColor(), "it should answer with something else");
        });
        context.runAtTick(70, () -> {
            context.assertTrue(!SpellClashes.isClashing(player), "the clash should be over");
            context.assertTrue(player.getVelocity().z < -0.5, "whoever does not click should lose");
            context.assertEquals(player.getHealth(), player.getMaxHealth(), "health after losing to it");
            context.assertTrue(!player.getMainHandStack().isEmpty(), "its Unhand should leave the wand where it is");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void anEmptyHandChangesWhatItDoes(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        OldFigureheadEntity figurehead = putUp(context, Mode.STILL);
        context.assertEquals(player.interact(figurehead, Hand.MAIN_HAND), ActionResult.PASS, "a click with a wand in hand");
        player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        for (Mode next : List.of(Mode.ANSWERS, Mode.DUELS, Mode.STILL, Mode.ANSWERS)) {
            player.interact(figurehead, Hand.MAIN_HAND);
            context.assertEquals(figurehead.mode(), next, "what it does after another click");
        }
        SpellRange.finish(context, player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void itComesDownForWhoeverSneaks(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        OldFigureheadEntity figurehead = putUp(context, Mode.STILL);
        player.attack(figurehead);
        context.assertTrue(figurehead.isAlive(), "a plain blow should not take it down");
        player.setSneaking(true);
        player.attack(figurehead);
        context.assertTrue(figurehead.isRemoved(), "it should have been taken down");
        List<ItemEntity> drops = context.getWorld().getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(8.0),
                drop -> drop.getStack().isOf(ModItems.OLD_FIGUREHEAD));
        context.assertEquals(drops.size(), 1, "figureheads on the ground");
        drops.forEach(ItemEntity::discard);
        SpellRange.finish(context, player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void itsItemPutsItUpFacingThePlayer(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        player.setYaw(0.0F);
        ItemStack stack = new ItemStack(ModItems.OLD_FIGUREHEAD, 2);
        player.setStackInHand(Hand.MAIN_HAND, stack);
        BlockPos ground = context.getAbsolutePos(SpellRange.TARGET.down());
        BlockHitResult click = new BlockHitResult(Vec3d.ofCenter(ground).add(0.0, 0.5, 0.0), Direction.UP, ground, false);
        ItemPlacementContext use = new ItemPlacementContext(player, Hand.MAIN_HAND, stack, click);
        context.assertTrue(stack.useOnBlock(use).isAccepted(), "it should have been put up");
        context.assertEquals(stack.getCount(), 1, "items left");
        List<OldFigureheadEntity> there = context.getEntitiesAround(ModEntities.OLD_FIGUREHEAD, SpellRange.TARGET, 1.0);
        context.assertEquals(there.size(), 1, "figureheads on the spot");
        context.assertTrue(Math.abs(MathHelper.wrapDegrees(there.getFirst().getYaw() - 180.0F)) < 0.1F, "it should look at whoever put it up");
        context.assertTrue(!stack.useOnBlock(use).isAccepted(), "a second one does not fit in the same place");
        SpellRange.finish(context, player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void itRemembersItsWays(TestContext context) {
        OldFigureheadEntity figurehead = putUp(context, Mode.DUELS);
        figurehead.struckBy(SpellCatalog.THRESHER, null);
        NbtCompound saved = figurehead.writeNbt(new NbtCompound());
        OldFigureheadEntity copy = ModEntities.OLD_FIGUREHEAD.create(context.getWorld());
        copy.readNbt(saved);
        context.assertEquals(copy.mode(), Mode.DUELS, "what it does");
        context.assertEquals(copy.lanternColor(), SpellCatalog.THRESHER.primaryColor(), "the colour of its lantern");
        context.complete();
    }
}
