package com.wizardingcraft.gametest;

import com.wizardingcraft.block.RimeIceBlock;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.SpellCastService;
import com.wizardingcraft.spell.SpellCatalog;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** What spells eleven to twenty do to the world. */
public final class GreaterSpellTests implements FabricGameTest {
    /** These two reach far beyond their own test. */
    private static final String WHALE = "wizardingcraft_whale";
    private static final String BLAST = "wizardingcraft_blast";

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = WHALE)
    public void lanternWhaleScattersTheUndeadAndLiftsTheDark(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 2_000));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 2_000));
        MobEntity husk = context.spawnMob(EntityType.HUSK, new BlockPos(1, 2, 4));
        husk.setTarget(player);
        SpellRange.castAt(context, player, SpellCatalog.LANTERN_WHALE, new Vec3d(1.5, 3.6, 6.0));
        context.runAtTick(SpellCatalog.LANTERN_WHALE.maxChargeTicks() + 2, () -> SpellCastService.handleRelease(player, player.getRotationVector()));
        context.runAtTick(60, () -> {
            context.assertTrue(husk.hasStatusEffect(StatusEffects.SLOWNESS), "the whale should have run into the husk");
            context.assertTrue(husk.getTarget() == null || husk.distanceTo(player) > 2.0F, "the husk should have been driven off");
            context.assertTrue(!player.hasStatusEffect(StatusEffects.DARKNESS), "Darkness should have lifted");
            context.assertTrue(!player.hasStatusEffect(StatusEffects.BLINDNESS), "Blindness should have lifted");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aBriefGatheringCallsNoWhale(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        SpellCastTests.cast(player, SpellCatalog.LANTERN_WHALE);
        context.runAtTick(3, () -> {
            SpellCastService.handleRelease(player, player.getRotationVector());
            context.assertTrue(!SpellCastTests.isResting(player, SpellCatalog.LANTERN_WHALE), "a fizzle should not start the cooldown");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = BLAST)
    public void shoreshatterHurtsAllAroundAndBreaksTheGround(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity husk = SpellRange.standHusk(context);
        MobEntity beside = context.spawnMob(EntityType.HUSK, new BlockPos(3, 2, 5));
        beside.setAiDisabled(true);
        SpellRange.castAt(context, player, SpellCatalog.SHORESHATTER, new Vec3d(1.5, 2.6, 5.5));
        context.runAtTick(14, () -> {
            float hurt = husk.getMaxHealth() - husk.getHealth();
            context.assertTrue(hurt > 11.0F && hurt < 14.1F, "14 damage, less a husk's little armour, came to " + hurt);
            context.assertTrue(beside.getHealth() < beside.getMaxHealth(), "whoever stands beside it should be hurt as well");
            context.assertTrue(player.getHealth() == player.getMaxHealth(), "the caster should not be hurt");
            long holes = BlockPos.stream(0, 1, 0, SpellRange.SIZE - 1, 1, SpellRange.SIZE - 2).filter(pos -> context.getBlockState(pos).isAir()).count();
            context.assertTrue(holes > 0, "the ground should have given way");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fogstepCarriesItsCasterToTheSpot(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        SpellRange.castAt(context, player, SpellCatalog.FOGSTEP, new Vec3d(5.5, 2.0, 5.5));
        context.runAtTick(12, () -> {
            SpellCastService.handleRelease(player, player.getRotationVector());
            Vec3d here = context.getRelative(player.getPos());
            context.assertTrue(here.distanceTo(new Vec3d(5.5, 2.0, 5.5)) < 0.8, "the caster ended up at " + here);
            context.assertTrue(context.getWorld().isSpaceEmpty(player), "the caster should not be stuck in anything");
            context.assertTrue(SpellCastTests.isResting(player, SpellCatalog.FOGSTEP), "the spell should rest now");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fogstepDoesNotGoThroughWalls(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        for (int up = 2; up <= 4; up++) {
            for (int x = 0; x <= 3; x++) {
                context.setBlockState(new BlockPos(x, up, 2), Blocks.STONE);
            }
        }
        Vec3d before = player.getPos();
        SpellRange.castAt(context, player, SpellCatalog.FOGSTEP, new Vec3d(1.5, 3.62, 6.0));
        context.runAtTick(12, () -> {
            SpellCastService.handleRelease(player, player.getRotationVector());
            context.assertEquals(player.getPos(), before, "where the caster stands");
            context.assertTrue(!SpellCastTests.isResting(player, SpellCatalog.FOGSTEP), "a fizzle should not start the cooldown");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lodecallBringsAWholeHeapAndNothingElse(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        drop(context, Items.DIAMOND, new Vec3d(1.5, 2.0, 5.5));
        drop(context, Items.EMERALD, new Vec3d(2.4, 2.0, 5.2));
        ItemEntity elsewhere = drop(context, Items.APPLE, new Vec3d(6.5, 2.0, 1.5));
        SpellRange.castAt(context, player, SpellCatalog.LODECALL, new Vec3d(1.5, 2.1, 5.5));
        context.runAtTick(30, () -> {
            context.assertEquals(player.getInventory().count(Items.DIAMOND), 1, "diamonds in the bag");
            context.assertEquals(player.getInventory().count(Items.EMERALD), 1, "emeralds in the bag");
            context.assertTrue(elsewhere.isAlive(), "the apple is too far away to come along");
            SpellRange.finish(context, player);
        });
    }

    private static ItemEntity drop(TestContext context, Item item, Vec3d where) {
        Vec3d pos = context.getAbsolute(where);
        ItemEntity dropped = new ItemEntity(context.getWorld(), pos.x, pos.y, pos.z, new ItemStack(item), 0.0, 0.0, 0.0);
        context.getWorld().spawnEntity(dropped);
        return dropped;
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lodecallWithNothingToCallIsFree(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        SpellRange.castAt(context, player, SpellCatalog.LODECALL, new Vec3d(1.5, 2.1, 5.5));
        context.assertTrue(!SpellCastTests.isResting(player, SpellCatalog.LODECALL), "a fizzle should not start the cooldown");
        SpellRange.finish(context, player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void squallBlowsMonstersAndArrowsAway(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity husk = context.spawnMob(EntityType.HUSK, new BlockPos(2, 2, 3));
        double before = husk.getZ();
        Vec3d from = context.getAbsolute(new Vec3d(1.3, 3.5, 4.0));
        ArrowEntity arrow = new ArrowEntity(context.getWorld(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
        arrow.setVelocity(0.0, 0.0, -0.4);
        context.getWorld().spawnEntity(arrow);
        SpellRange.castAt(context, player, SpellCatalog.SQUALL, new Vec3d(1.5, 3.2, 6.0));
        context.runAtTick(3, () -> {
            context.assertTrue(arrow.getOwner() == player, "the arrow should now belong to the caster");
            context.assertTrue(arrow.getZ() > from.z, "the arrow should be on its way back");
        });
        context.runAtTick(8, () -> {
            context.assertTrue(husk.getZ() > before + 1.5, "the husk was only blown " + (husk.getZ() - before) + " blocks");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void rimebindLocksCreaturesInIceAndFreezesWater(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        BlockPos water = new BlockPos(1, 1, 3);
        context.setBlockState(water.down(), Blocks.STONE);
        context.setBlockState(water, Blocks.WATER);
        MobEntity husk = context.spawnMob(EntityType.HUSK, SpellRange.TARGET);
        SpellRange.castAt(context, player, SpellCatalog.RIMEBIND, SpellRange.chestOf(context, husk));
        context.runAtTick(10, () -> {
            context.assertTrue(husk.hasStatusEffect(ModStatusEffects.RIMEBOUND), "the husk should be stuck in ice");
            context.expectBlock(ModBlocks.RIME_ICE, water);
            ServerWorld world = context.getWorld();
            BlockPos ice = context.getAbsolutePos(water);
            for (int cracks = 1; cracks <= 3; cracks++) {
                world.getBlockState(ice).scheduledTick(world, ice, world.random);
                context.expectBlockProperty(water, RimeIceBlock.CRACKS, cracks);
            }
            world.getBlockState(ice).scheduledTick(world, ice, world.random);
            context.expectBlock(Blocks.WATER, water);
        });
        Vec3d[] caughtAt = new Vec3d[1];
        context.runAtTick(15, () -> caughtAt[0] = husk.getPos());
        context.runAtTick(70, () -> {
            context.assertTrue(husk.getPos().distanceTo(caughtAt[0]) < 0.05, "the husk should not have moved");
            husk.removeStatusEffect(ModStatusEffects.RIMEBOUND);
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mendlightHealsAFriendAndTakesThePoisonOut(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity pig = context.spawnMob(EntityType.PIG, SpellRange.TARGET);
        pig.setAiDisabled(true);
        pig.setHealth(2.0F);
        pig.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 2_000));
        player.setHealth(9.0F);
        SpellRange.castAt(context, player, SpellCatalog.MENDLIGHT, SpellRange.chestOf(context, pig));
        context.assertEquals(pig.getHealth(), 8.0F, "health after 6 points of healing");
        context.assertTrue(!pig.hasStatusEffect(StatusEffects.WITHER), "Wither should be gone");
        context.assertEquals(player.getHealth(), 9.0F, "the caster's own health");
        SpellRange.finish(context, player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mendlightHealsASneakingCaster(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity pig = context.spawnMob(EntityType.PIG, SpellRange.TARGET);
        pig.setAiDisabled(true);
        pig.setHealth(2.0F);
        player.setHealth(9.0F);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 2_000));
        player.setSneaking(true);
        SpellRange.castAt(context, player, SpellCatalog.MENDLIGHT, SpellRange.chestOf(context, pig));
        context.assertEquals(player.getHealth(), 15.0F, "health after 6 points of healing");
        context.assertTrue(!player.hasStatusEffect(StatusEffects.POISON), "Poison should be gone");
        context.assertEquals(pig.getHealth(), 2.0F, "the pig's health");
        SpellRange.finish(context, player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void tomfooleryMakesMonstersSmallAndHarmless(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity husk = context.spawnMob(EntityType.HUSK, new BlockPos(1, 2, 3));
        husk.setTarget(player);
        SpellRange.castAt(context, player, SpellCatalog.TOMFOOLERY, SpellRange.chestOf(context, husk));
        context.runAtTick(8, () -> {
            context.assertTrue(husk.hasStatusEffect(ModStatusEffects.TOMFOOLERY), "the husk should be in a silly mood");
            context.assertEquals(husk.getScale(), 0.5F, "its size");
        });
        context.runAtTick(60, () -> {
            context.assertEquals(player.getHealth(), player.getMaxHealth(), "health after two seconds next to a silly husk");
            context.assertTrue(husk.getTarget() == null, "the husk should have forgotten about the player");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 140)
    public void thresherCutsThreeTimesAndLeavesItBleeding(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        IronGolemEntity golem = context.spawnMob(EntityType.IRON_GOLEM, SpellRange.TARGET);
        golem.setAiDisabled(true);
        SpellRange.castAt(context, player, SpellCatalog.THRESHER, SpellRange.chestOf(context, golem));
        context.runAtTick(14, () -> {
            float hurt = golem.getMaxHealth() - golem.getHealth();
            context.assertTrue(hurt >= 18.0F && hurt <= 20.0F, "three cuts of 6 came to " + hurt);
            context.assertTrue(golem.hasStatusEffect(ModStatusEffects.BLEEDING), "it should be bleeding");
        });
        context.runAtTick(110, () -> {
            context.assertEquals(golem.getHealth(), golem.getMaxHealth() - 26.0F, "health after 18 damage and 4 seconds of bleeding");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void eclipseLanceEndsAlmostAnything(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        IronGolemEntity golem = context.spawnMob(EntityType.IRON_GOLEM, SpellRange.TARGET);
        golem.setAiDisabled(true);
        SpellRange.castAt(context, player, SpellCatalog.ECLIPSE_LANCE, SpellRange.chestOf(context, golem));
        context.runAtTick(SpellCatalog.ECLIPSE_LANCE.windupTicks() - 1, () -> context.assertTrue(golem.isAlive(), "it takes a moment to gather"));
        context.runAtTick(16, () -> {
            context.assertTrue(golem.isDead(), "the golem should be gone");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void eclipseLanceOnlyWoundsTheGreat(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity warden = context.spawnMob(EntityType.WARDEN, SpellRange.TARGET);
        warden.setAiDisabled(true);
        SpellRange.castAt(context, player, SpellCatalog.ECLIPSE_LANCE, SpellRange.chestOf(context, warden));
        context.runAtTick(16, () -> {
            context.assertEquals(warden.getHealth(), warden.getMaxHealth() - 80.0F, "health after 80 damage");
            warden.remove(Entity.RemovalReason.DISCARDED);
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void whateverIsStuckInIceCannotCast(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        player.addStatusEffect(new StatusEffectInstance(ModStatusEffects.RIMEBOUND, 100));
        SpellCastTests.cast(player, SpellCatalog.UNHAND);
        context.assertTrue(!SpellCastTests.isResting(player, SpellCatalog.UNHAND), "nothing should have been cast");
        SpellRange.finish(context, player);
    }

    /** Rime ice counts as ice for whoever walks on it, but it never leaves the world for good. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void brokenRimeIceTurnsBackIntoWater(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        BlockPos spot = new BlockPos(3, 1, 3);
        context.setBlockState(spot.down(), Blocks.STONE);
        context.setBlockState(spot, ModBlocks.RIME_ICE);
        BlockState ice = context.getBlockState(spot);
        context.assertTrue(ice.getBlock().getSlipperiness() > 0.6F, "it should be slippery");
        player.interactionManager.tryBreakBlock(context.getAbsolutePos(spot));
        context.expectBlock(Blocks.WATER, spot);
        SpellRange.finish(context, player);
    }
}
