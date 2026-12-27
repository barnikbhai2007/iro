package com.wizardingcraft.gametest;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.item.LessonPageItem;
import com.wizardingcraft.item.WandBond;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.SpellCastService;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.effect.Wicklights;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.LeveledCauldronBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** What the first ten spells do to the world, and what comes out of boxes and lesson pages. */
public final class SpellEffectTests implements FabricGameTest {
    /** A dome is wider than one test, so it gets the world to itself. */
    private static final String ALONE = "wizardingcraft_dome";

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wicklightBurnsUntilItIsPinchedOut(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        SpellCastTests.cast(player, SpellCatalog.WICKLIGHT);
        context.runAtTick(5, () -> context.assertEquals(countWicklights(context), 1L, "lights around the caster"));
        context.runAtTick(15, () -> {
            float mana = WizardDataManager.get(player).mana();
            SpellCastTests.cast(player, SpellCatalog.WICKLIGHT);
            context.assertTrue(!Wicklights.isBurning(player), "the second cast should pinch it out");
            context.assertEquals(countWicklights(context), 0L, "lights left behind");
            context.assertEquals(WizardDataManager.get(player).mana(), mana, "mana after pinching it out");
            SpellRange.finish(context, player);
        });
    }

    private static long countWicklights(TestContext context) {
        return BlockPos.stream(0, 0, 0, SpellRange.SIZE - 1, SpellRange.SIZE - 1, SpellRange.SIZE - 1)
                .filter(pos -> context.getBlockState(pos).isOf(ModBlocks.WICKLIGHT)).count();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void unhandThrowsTheWeaponAside(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity husk = SpellRange.standHusk(context);
        husk.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        SpellRange.castAt(context, player, SpellCatalog.UNHAND, SpellRange.chestOf(context, husk));
        context.runAtTick(12, () -> {
            context.assertTrue(husk.getMainHandStack().isEmpty(), "the husk should have lost its sword");
            context.assertEquals(husk.getHealth(), husk.getMaxHealth() - 4.0F, "health after 4 damage");
            ItemEntity sword = context.getWorld().getEntitiesByType(EntityType.ITEM, husk.getBoundingBox().expand(8.0),
                    item -> item.getStack().isOf(Items.IRON_SWORD)).stream().findFirst().orElse(null);
            context.assertTrue(sword != null, "the sword should lie somewhere");
            context.assertTrue(sword.distanceTo(husk) > 1.5F, "the sword should have flown aside");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bellstrikeDazes(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity husk = SpellRange.standHusk(context);
        SpellRange.castAt(context, player, SpellCatalog.BELLSTRIKE, SpellRange.chestOf(context, husk));
        context.runAtTick(12, () -> {
            context.assertEquals(husk.getHealth(), husk.getMaxHealth() - 7.0F, "health after 7 damage");
            context.assertEquals(husk.getStatusEffect(StatusEffects.SLOWNESS).getAmplifier(), 3, "level of slowness, from zero");
            context.assertEquals(husk.getStatusEffect(StatusEffects.WEAKNESS).getAmplifier(), 1, "level of weakness, from zero");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void stonestillHoldsACreatureInItsTracks(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity husk = context.spawnMob(EntityType.HUSK, SpellRange.TARGET);
        SpellRange.castAt(context, player, SpellCatalog.STONESTILL, SpellRange.chestOf(context, husk));
        context.runAtTick(15, () -> {
            context.assertTrue(husk.hasStatusEffect(ModStatusEffects.STONESTILL), "the husk should be held");
            Vec3d caughtAt = husk.getPos();
            husk.setTarget(player);
            context.runAtTick(60, () -> {
                context.assertTrue(husk.getPos().distanceTo(caughtAt) < 0.05, "the husk moved " + husk.getPos().distanceTo(caughtAt) + " blocks");
                SpellRange.finish(context, player);
            });
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void theStilledCannotCast(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        player.addStatusEffect(new StatusEffectInstance(ModStatusEffects.STONESTILL, 100));
        SpellCastTests.cast(player, SpellCatalog.UNHAND);
        context.assertEquals(WizardDataManager.get(player).mana(), 100.0F, "mana after a cast that should not have happened");
        SpellRange.finish(context, player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void driftgraspCarriesACreatureWhereItsCasterLooks(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity pig = context.spawnMob(EntityType.PIG, SpellRange.TARGET);
        SpellRange.castAt(context, player, SpellCatalog.DRIFTGRASP, SpellRange.chestOf(context, pig));
        double ground = pig.getY();
        player.lookAt(EntityAnchor.EYES, context.getAbsolute(new Vec3d(1.5, 6.0, 4.5)));
        context.runAtTick(25, () -> {
            context.assertTrue(pig.getY() > ground + 1.5, "the pig should be in the air, not " + (pig.getY() - ground) + " blocks up");
            SpellCastService.handleRelease(player, player.getRotationVector());
        });
        context.runAtTick(60, () -> {
            context.assertTrue(pig.getY() < ground + 0.5, "the pig should have come down again");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mirrorwardSendsArrowsBack(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        SpellRange.castAt(context, player, SpellCatalog.MIRRORWARD, new Vec3d(1.5, 2.0 + player.getStandingEyeHeight(), 6.0));
        context.runAtTick(3, () -> {
            Vec3d from = context.getAbsolute(new Vec3d(1.5, 2.0 + player.getStandingEyeHeight(), 6.0));
            ArrowEntity arrow = new ArrowEntity(context.getWorld(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
            arrow.setVelocity(0.0, 0.0, -1.2);
            context.getWorld().spawnEntity(arrow);
            context.runAtTick(12, () -> {
                context.assertTrue(arrow.getOwner() == player, "the arrow should now belong to the caster");
                context.assertTrue(arrow.getZ() > player.getZ() + 1.5, "the arrow should not have come through");
                context.assertEquals(player.getHealth(), player.getMaxHealth(), "health behind the pane");
                SpellCastService.handleRelease(player, player.getRotationVector());
                SpellRange.finish(context, player);
            });
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = ALONE)
    public void safeHarborThrowsMonstersOutAndHealsFriends(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity husk = context.spawnMob(EntityType.HUSK, new BlockPos(4, 2, 3));
        player.setHealth(10.0F);
        SpellRange.castAt(context, player, SpellCatalog.SAFE_HARBOR, new Vec3d(1.5, 2.0, 1.6));
        Vec3d middle = player.getPos();
        context.runAtTick(50, () -> {
            double away = husk.getPos().subtract(middle).horizontalLength();
            context.assertTrue(away > 6.0, "the husk is only " + away + " blocks away");
            context.assertTrue(player.getHealth() > 10.0F, "the caster should have healed");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hearthroarLightsFiresAndMeltsIce(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        BlockPos campfire = new BlockPos(1, 2, 3);
        BlockPos ice = new BlockPos(2, 2, 5);
        context.setBlockState(campfire, Blocks.CAMPFIRE.getDefaultState().with(CampfireBlock.LIT, false));
        context.setBlockState(ice, Blocks.ICE);
        MobEntity husk = SpellRange.standHusk(context);
        SpellRange.castAt(context, player, SpellCatalog.HEARTHROAR, new Vec3d(1.7, 2.8, 5.0));
        // Before the water from the ice gets there.
        context.runAtTick(6, () -> context.assertTrue(husk.isOnFire(), "the husk should be burning"));
        context.runAtTick(15, () -> {
            context.expectBlockProperty(campfire, CampfireBlock.LIT, true);
            context.assertTrue(!context.getBlockState(ice).isOf(Blocks.ICE), "the ice should have melted");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void breakwaterPutsFiresOutAndFillsCauldrons(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        BlockPos campfire = new BlockPos(2, 2, 4);
        context.setBlockState(campfire, Blocks.CAMPFIRE);
        context.setBlockState(SpellRange.TARGET, Blocks.CAULDRON);
        SpellRange.castAt(context, player, SpellCatalog.BREAKWATER, new Vec3d(1.5, 2.9, 5.0));
        context.runAtTick(18, () -> {
            context.expectBlockProperty(campfire, CampfireBlock.LIT, false);
            context.expectBlock(Blocks.WATER_CAULDRON, SpellRange.TARGET);
            context.expectBlockProperty(SpellRange.TARGET, LeveledCauldronBlock.LEVEL, 3);
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void breakwaterScaldsBlazes(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        MobEntity blaze = context.spawnMob(EntityType.BLAZE, SpellRange.TARGET);
        blaze.setAiDisabled(true);
        SpellRange.castAt(context, player, SpellCatalog.BREAKWATER, SpellRange.chestOf(context, blaze));
        context.runAtTick(14, () -> {
            context.assertEquals(blaze.getHealth(), blaze.getMaxHealth() - 10.0F, "health after 10 damage");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void latchliftOpensIronDoors(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        context.setBlockState(SpellRange.TARGET, Blocks.IRON_DOOR);
        context.setBlockState(SpellRange.TARGET.up(), Blocks.IRON_DOOR.getDefaultState().with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        SpellRange.castAt(context, player, SpellCatalog.LATCHLIFT, new Vec3d(1.5, 3.4, 5.5));
        context.runAtTick(12, () -> {
            context.expectBlockProperty(SpellRange.TARGET, DoorBlock.OPEN, true);
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void latchliftUnlocksChests(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        context.setBlockState(SpellRange.TARGET, Blocks.CHEST);
        ChestBlockEntity chest = context.getBlockEntity(SpellRange.TARGET);
        NbtCompound nbt = chest.createNbt(context.getWorld().getRegistryManager());
        nbt.putString("Lock", "a key nobody has");
        chest.read(nbt, context.getWorld().getRegistryManager());
        context.assertTrue(!chest.checkUnlocked(player), "the chest should start out locked");
        SpellRange.castAt(context, player, SpellCatalog.LATCHLIFT, new Vec3d(1.5, 2.5, 5.5));
        context.runAtTick(12, () -> {
            context.assertTrue(chest.checkUnlocked(player), "the chest should be unlocked");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void theWandwrightsBoxHoldsAWandForItsOwner(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.LODESTAR);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.WANDWRIGHTS_BOX));
        ItemStack wand = player.getMainHandStack().use(context.getWorld(), player, Hand.MAIN_HAND).getValue();
        WandBond bond = wand.get(ModComponents.WAND_BOND);
        context.assertTrue(bond != null && bond.owner().equals(player.getUuid()), "the wand should know its owner");
        context.assertEquals(WizardDataManager.get(player).boundWand().orElseThrow(), bond.wand(), "the wand its owner remembers");
        context.assertTrue(!wand.isOf(ModItems.WANDS.get(WandKind.LODESTAR)), "the Lodestar should not come out of a box");
        SpellRange.finish(context, player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aLessonPageTeachesItsSpellOnce(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        ItemStack pages = LessonPageItem.teaching(SpellCatalog.THRESHER).copyWithCount(2);
        player.setStackInHand(Hand.MAIN_HAND, pages);
        context.assertTrue(!WizardDataManager.get(player).knows(SpellCatalog.THRESHER.id()), "Thresher should be new to them");
        pages.use(context.getWorld(), player, Hand.MAIN_HAND);
        context.assertTrue(WizardDataManager.get(player).knows(SpellCatalog.THRESHER.id()), "Thresher should have been learned");
        context.assertEquals(WizardDataManager.get(player).selectedSpell(), SpellCatalog.THRESHER.id(), "spell in hand");
        pages.use(context.getWorld(), player, Hand.MAIN_HAND);
        context.assertEquals(pages.getCount(), 1, "pages left after reading the same lesson twice");
        SpellRange.finish(context, player);
    }
}
