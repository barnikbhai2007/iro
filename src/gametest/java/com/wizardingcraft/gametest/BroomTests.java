package com.wizardingcraft.gametest;

import com.wizardingcraft.broom.BroomCalling;
import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomInput;
import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.item.BroomItem;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Mounting, leaving, taking away and calling brooms. How they fly is up to the rider's own client, see BroomFlightTest. */
public final class BroomTests implements FabricGameTest {
    private static ItemStack stack(BroomKind kind) {
        return new ItemStack(ModItems.BROOMS.get(kind));
    }

    /** Uses a broom item, as a click into the air does. */
    private static BroomEntity mount(TestContext context, ServerPlayerEntity player, ItemStack stack) {
        player.setStackInHand(Hand.MAIN_HAND, stack);
        player.interactionManager.interactItem(player, context.getWorld(), player.getMainHandStack(), Hand.MAIN_HAND);
        if (!(player.getVehicle() instanceof BroomEntity broom)) {
            throw new GameTestException("the player should be on a broom");
        }
        return broom;
    }

    private static void finish(TestContext context, ServerPlayerEntity player, BroomEntity... brooms) {
        player.stopRiding();
        TestPlayers.leave(player);
        for (BroomEntity broom : brooms) {
            broom.discard();
        }
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void usingTheItemMountsAndBindsTheBroom(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        BroomEntity broom = mount(context, player, stack(BroomKind.STORMPETREL));
        context.assertTrue(player.getMainHandStack().isEmpty(), "the broom should have left the hand");
        context.assertEquals(broom.kind(), BroomKind.STORMPETREL, "the kind of broom");
        context.assertEquals(WizardDataManager.get(player).boundBroom(), Optional.of(broom.getUuid()), "the bound broom");
        context.assertTrue(broom.getControllingPassenger() == player, "the rider should fly it");
        finish(context, player, broom);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aSneakingClickTakesTheSameBroomBack(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        ItemStack named = stack(BroomKind.SANDPIPER);
        named.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Splinter"));
        BroomEntity broom = mount(context, player, named);
        UUID id = broom.getUuid();
        player.stopRiding();
        context.assertEquals(broom.interact(player, Hand.MAIN_HAND), ActionResult.CONSUME, "an ordinary click");
        context.assertTrue(player.getVehicle() == broom, "an ordinary click should mount it");
        player.stopRiding();
        player.setSneaking(true);
        broom.interact(player, Hand.MAIN_HAND);
        player.setSneaking(false);
        ItemStack taken = player.getMainHandStack();
        context.assertTrue(broom.isRemoved() && taken.isOf(ModItems.BROOMS.get(BroomKind.SANDPIPER)), "the broom should be in the hand");
        context.assertEquals(taken.get(ModComponents.BROOM_ID), id, "the identity in the item");
        context.assertEquals(taken.getName().getString(), "Splinter", "its name");
        player.getItemCooldownManager().remove(taken.getItem());
        BroomEntity again = mount(context, player, taken);
        context.assertEquals(again.getUuid(), id, "the identity after it has been in a bag");
        finish(context, player, again);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void jumpingOffHighUpIsAGentleFall(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        BroomEntity broom = mount(context, player, stack(BroomKind.PEREGRINE));
        player.stopRiding();
        context.assertFalse(player.hasStatusEffect(StatusEffects.SLOW_FALLING), "getting off near the ground needs no help");
        broom.carry(player);
        broom.setPosition(broom.getPos().add(0.0, 5.0, 0.0));
        broom.updatePassengerPosition(player);
        broom.setVelocity(0.3, 0.0, 0.0);
        player.stopRiding();
        context.assertTrue(player.hasStatusEffect(StatusEffects.SLOW_FALLING), "it should be a gentle fall");
        context.assertEquals(player.getStatusEffect(StatusEffects.SLOW_FALLING).getDuration(), 60, "ticks of gentle falling");
        context.runAtTick(3, () -> {
            context.assertTrue(player.getVelocity().x > 0.2, "the rider should have kept their speed");
            finish(context, player, broom);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aBroomRemembersWhatItIs(TestContext context) {
        BroomEntity broom = context.spawnEntity(ModEntities.BROOM, new BlockPos(3, 2, 3));
        broom.setKind(BroomKind.PEREGRINE);
        broom.lend();
        NbtCompound saved = broom.writeNbt(new NbtCompound());
        broom.discard();
        BroomEntity loaded = new BroomEntity(ModEntities.BROOM, context.getWorld());
        loaded.readNbt(saved);
        context.assertEquals(loaded.kind(), BroomKind.PEREGRINE, "the kind of broom");
        context.assertTrue(loaded.isLoaned(), "it should still be a loan");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aBlowTakesDownAnEmptyBroomOnly(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        BroomEntity broom = mount(context, player, stack(BroomKind.SANDPIPER));
        context.assertFalse(broom.damage(player.getDamageSources().playerAttack(player), 1.0F), "a ridden broom should shrug it off");
        player.stopRiding();
        player.attack(broom);
        context.assertTrue(broom.isRemoved(), "an empty broom should come down");
        List<ItemEntity> dropped = context.getEntitiesAround(EntityType.ITEM, new BlockPos(1, 2, 1), 4.0);
        context.assertTrue(dropped.stream().anyMatch(item -> item.getStack().isOf(ModItems.BROOMS.get(BroomKind.SANDPIPER))), "it should drop itself");
        dropped.forEach(ItemEntity::discard);
        finish(context, player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aLoanedBroomGoesOnceNobodyRidesIt(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        BroomEntity broom = context.spawnEntity(ModEntities.BROOM, new BlockPos(3, 2, 3));
        broom.lend();
        broom.carry(player);
        context.assertEquals(WizardDataManager.get(player).boundBroom(), Optional.empty(), "a loan should not be bound");
        player.stopRiding();
        player.setSneaking(true);
        context.assertEquals(broom.interact(player, Hand.MAIN_HAND), ActionResult.PASS, "taking a loan away");
        player.setSneaking(false);
        context.runAtTick(50, () -> {
            context.assertTrue(broom.isRemoved(), "the loan should have gone back");
            finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void theServerFliesComputerPlayers(TestContext context) {
        BroomEntity broom = context.spawnEntity(ModEntities.BROOM, new BlockPos(3, 6, 0));
        broom.setKind(BroomKind.SANDPIPER);
        broom.setPosition(broom.getPos().add(0.0, 40.0, 0.0));
        MobEntity pilot = context.spawnMob(EntityType.VILLAGER, new BlockPos(3, 2, 3));
        pilot.setAiDisabled(true);
        pilot.startRiding(broom, true);
        Vec3d start = broom.getPos();
        for (int tick = 1; tick < 40; tick++) {
            context.runAtTick(tick, () -> broom.steer(new BroomInput(0.0F, 0.0F, 1.0F, false, false)));
        }
        context.runAtTick(40, () -> {
            context.assertTrue(broom.getZ() - start.z > 8.0, "it should have flown ahead, not " + (broom.getZ() - start.z));
            context.assertTrue(Math.abs(broom.getY() - start.y) < 0.1, "it should have kept its height");
            broom.knock(new Vec3d(0.0, 0.0, -1.0));
            context.assertTrue(broom.wobble(0.0F) > 0.9F, "a knock should shake it");
            pilot.discard();
            broom.discard();
            context.complete();
        });
    }

    // Out in the open, where it need not go over any roof.
    @GameTest(templateName = EMPTY_STRUCTURE, skyAccess = true)
    public void aFreeBroomComesWhenItIsCalled(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        context.assertTrue(BroomCalling.call(player) == null, "there is no broom to call yet");
        BroomEntity broom = mount(context, player, stack(BroomKind.STORMPETREL));
        player.stopRiding();
        broom.setPosition(context.getAbsolute(new Vec3d(6.5, 3.0, 6.5)));
        BroomCalling.whistle(player);
        context.assertTrue(broom.isOnErrand(), "the broom should be on its way");
        context.runAtTick(45, () -> {
            double distance = broom.getPos().subtract(player.getPos()).horizontalLength();
            context.assertTrue(distance < 2.0, "it should have come, but is " + distance + " blocks away");
            context.assertFalse(broom.isOnErrand(), "it should be waiting now");
            finish(context, player, broom);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aBroomInTheBagComesOutWhenItIsCalled(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        player.getInventory().setStack(20, stack(BroomKind.PEREGRINE));
        BroomEntity broom = BroomCalling.call(player);
        context.assertTrue(broom != null && broom.kind() == BroomKind.PEREGRINE, "the broom should have sprung out");
        context.assertTrue(player.getInventory().getStack(20).isEmpty(), "it should not be in the bag any more");
        finish(context, player, broom);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aBroomFarAwayIsMadeAnewAndTheOldOneGoes(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        BroomEntity broom = mount(context, player, stack(BroomKind.SANDPIPER));
        UUID id = broom.getUuid();
        player.stopRiding();
        // What is saved here is what will be loaded again when somebody comes back to the place.
        NbtCompound leftBehind = broom.writeNbt(new NbtCompound());
        broom.setPosition(broom.getPos().add(0.0, 300.0, 0.0));
        BroomEntity called = BroomCalling.call(player);
        context.assertTrue(called != null && called != broom, "another copy should be coming");
        context.assertEquals(called.getUuid(), id, "the identity of the broom");
        context.assertTrue(broom.isRemoved(), "the one far away should be gone");
        BroomEntity stale = new BroomEntity(ModEntities.BROOM, context.getWorld());
        stale.readNbt(leftBehind);
        stale.tick();
        context.assertTrue(stale.isRemoved(), "an old copy should go when it is loaded");
        finish(context, player, called);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aCopiedItemIsABroomOfItsOwn(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        BroomEntity broom = mount(context, player, stack(BroomKind.SANDPIPER));
        player.stopRiding();
        BroomEntity copy = BroomItem.release(context.getWorld(), broom.asStack(), context.getAbsolute(new Vec3d(5.0, 2.0, 5.0)), 0.0F);
        context.assertFalse(copy.getUuid().equals(broom.getUuid()), "two brooms cannot be the same one");
        finish(context, player, broom, copy);
    }
}
