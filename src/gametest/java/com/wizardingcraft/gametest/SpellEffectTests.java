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
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.effect.Wicklights;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.LeveledCauldronBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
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

/** What spells do to the world. Each is cast by a player at one end of a short range with a wall behind the target. */
public final class SpellEffectTests implements FabricGameTest {
    private static final int SIZE = 8;
    private static final BlockPos TARGET = new BlockPos(1, 2, 5);
    /** A dome is wider than one test, so it gets the world to itself. */
    private static final String ALONE = "wizardingcraft_dome";

    private static ServerPlayerEntity joinRange(TestContext context, WandKind wand) {
        for (int x = 0; x < SIZE; x++) {
            for (int across = 0; across < SIZE; across++) {
                context.setBlockState(new BlockPos(x, 1, across), Blocks.STONE);
                context.setBlockState(new BlockPos(x, across, SIZE - 1), Blocks.STONE);
            }
        }
        ServerPlayerEntity player = TestPlayers.join(context);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.WANDS.get(wand)));
        WizardDataManager.update(player, data -> data.withSpellsLearned(SpellCatalog.allIds()));
        return player;
    }

    private static void castAt(TestContext context, ServerPlayerEntity player, SpellDefinition spell, Vec3d target) {
        player.lookAt(EntityAnchor.EYES, context.getAbsolute(target));
        SpellCastTests.cast(player, spell);
    }

    /** Husks do not mind the sun. */
    private static MobEntity standHusk(TestContext context) {
        MobEntity husk = context.spawnMob(EntityType.HUSK, TARGET);
        husk.setAiDisabled(true);
        return husk;
    }

    private static Vec3d chestOf(TestContext context, LivingEntity target) {
        return context.getRelative(target.getPos()).add(0.0, target.getHeight() * 0.6, 0.0);
    }

    private static void finish(TestContext context, ServerPlayerEntity player) {
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wicklightBurnsUntilItIsPinchedOut(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        SpellCastTests.cast(player, SpellCatalog.WICKLIGHT);
        context.runAtTick(5, () -> context.assertEquals(countWicklights(context), 1L, "lights around the caster"));
        context.runAtTick(15, () -> {
            float mana = WizardDataManager.get(player).mana();
            SpellCastTests.cast(player, SpellCatalog.WICKLIGHT);
            context.assertTrue(!Wicklights.isBurning(player), "the second cast should pinch it out");
            context.assertEquals(countWicklights(context), 0L, "lights left behind");
            context.assertEquals(WizardDataManager.get(player).mana(), mana, "mana after pinching it out");
            finish(context, player);
        });
    }

    private static long countWicklights(TestContext context) {
        return BlockPos.stream(0, 0, 0, SIZE - 1, SIZE - 1, SIZE - 1)
                .filter(pos -> context.getBlockState(pos).isOf(ModBlocks.WICKLIGHT)).count();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void unhandThrowsTheWeaponAside(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        MobEntity husk = standHusk(context);
        husk.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        castAt(context, player, SpellCatalog.UNHAND, chestOf(context, husk));
        context.runAtTick(12, () -> {
            context.assertTrue(husk.getMainHandStack().isEmpty(), "the husk should have lost its sword");
            context.assertEquals(husk.getHealth(), husk.getMaxHealth() - 4.0F, "health after 4 damage");
            ItemEntity sword = context.getWorld().getEntitiesByType(EntityType.ITEM, husk.getBoundingBox().expand(8.0),
                    item -> item.getStack().isOf(Items.IRON_SWORD)).stream().findFirst().orElse(null);
            context.assertTrue(sword != null, "the sword should lie somewhere");
            context.assertTrue(sword.distanceTo(husk) > 1.5F, "the sword should have flown aside");
            finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bellstrikeDazes(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        MobEntity husk = standHusk(context);
        castAt(context, player, SpellCatalog.BELLSTRIKE, chestOf(context, husk));
        context.runAtTick(12, () -> {
            context.assertEquals(husk.getHealth(), husk.getMaxHealth() - 7.0F, "health after 7 damage");
            context.assertEquals(husk.getStatusEffect(StatusEffects.SLOWNESS).getAmplifier(), 3, "level of slowness, from zero");
            context.assertEquals(husk.getStatusEffect(StatusEffects.WEAKNESS).getAmplifier(), 1, "level of weakness, from zero");
            finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void stonestillHoldsACreatureInItsTracks(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        MobEntity husk = context.spawnMob(EntityType.HUSK, TARGET);
        castAt(context, player, SpellCatalog.STONESTILL, chestOf(context, husk));
        context.runAtTick(15, () -> {
            context.assertTrue(husk.hasStatusEffect(ModStatusEffects.STONESTILL), "the husk should be held");
            Vec3d caughtAt = husk.getPos();
            husk.setTarget(player);
            context.runAtTick(60, () -> {
                context.assertTrue(husk.getPos().distanceTo(caughtAt) < 0.05, "the husk moved " + husk.getPos().distanceTo(caughtAt) + " blocks");
                finish(context, player);
            });
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void theStilledCannotCast(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        player.addStatusEffect(new StatusEffectInstance(ModStatusEffects.STONESTILL, 100));
        SpellCastTests.cast(player, SpellCatalog.UNHAND);
        context.assertEquals(WizardDataManager.get(player).mana(), 100.0F, "mana after a cast that should not have happened");
        finish(context, player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void driftgraspCarriesACreatureWhereItsCasterLooks(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        MobEntity pig = context.spawnMob(EntityType.PIG, TARGET);
        castAt(context, player, SpellCatalog.DRIFTGRASP, chestOf(context, pig));
        double ground = pig.getY();
        player.lookAt(EntityAnchor.EYES, context.getAbsolute(new Vec3d(1.5, 6.0, 4.5)));
        context.runAtTick(25, () -> {
            context.assertTrue(pig.getY() > ground + 1.5, "the pig should be in the air, not " + (pig.getY() - ground) + " blocks up");
            SpellCastService.handleRelease(player, player.getRotationVector());
        });
        context.runAtTick(60, () -> {
            context.assertTrue(pig.getY() < ground + 0.5, "the pig should have come down again");
            finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mirrorwardSendsArrowsBack(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        castAt(context, player, SpellCatalog.MIRRORWARD, new Vec3d(1.5, 2.0 + player.getStandingEyeHeight(), 6.0));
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
                finish(context, player);
            });
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = ALONE)
    public void safeHarborThrowsMonstersOutAndHealsFriends(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        MobEntity husk = context.spawnMob(EntityType.HUSK, new BlockPos(4, 2, 3));
        player.setHealth(10.0F);
        castAt(context, player, SpellCatalog.SAFE_HARBOR, new Vec3d(1.5, 2.0, 1.6));
        Vec3d middle = player.getPos();
        context.runAtTick(50, () -> {
            double away = husk.getPos().subtract(middle).horizontalLength();
            context.assertTrue(away > 6.0, "the husk is only " + away + " blocks away");
            context.assertTrue(player.getHealth() > 10.0F, "the caster should have healed");
            finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hearthroarLightsFiresAndMeltsIce(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        BlockPos campfire = new BlockPos(1, 2, 3);
        BlockPos ice = new BlockPos(2, 2, 5);
        context.setBlockState(campfire, Blocks.CAMPFIRE.getDefaultState().with(CampfireBlock.LIT, false));
        context.setBlockState(ice, Blocks.ICE);
        MobEntity husk = standHusk(context);
        castAt(context, player, SpellCatalog.HEARTHROAR, new Vec3d(1.7, 2.8, 5.0));
        // Before the water from the ice gets there.
        context.runAtTick(6, () -> context.assertTrue(husk.isOnFire(), "the husk should be burning"));
        context.runAtTick(15, () -> {
            context.expectBlockProperty(campfire, CampfireBlock.LIT, true);
            context.assertTrue(!context.getBlockState(ice).isOf(Blocks.ICE), "the ice should have melted");
            finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void breakwaterPutsFiresOutAndFillsCauldrons(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        BlockPos campfire = new BlockPos(2, 2, 4);
        context.setBlockState(campfire, Blocks.CAMPFIRE);
        context.setBlockState(TARGET, Blocks.CAULDRON);
        castAt(context, player, SpellCatalog.BREAKWATER, new Vec3d(1.5, 2.9, 5.0));
        context.runAtTick(18, () -> {
            context.expectBlockProperty(campfire, CampfireBlock.LIT, false);
            context.expectBlock(Blocks.WATER_CAULDRON, TARGET);
            context.expectBlockProperty(TARGET, LeveledCauldronBlock.LEVEL, 3);
            finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void breakwaterScaldsBlazes(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        MobEntity blaze = context.spawnMob(EntityType.BLAZE, TARGET);
        blaze.setAiDisabled(true);
        castAt(context, player, SpellCatalog.BREAKWATER, chestOf(context, blaze));
        context.runAtTick(14, () -> {
            context.assertEquals(blaze.getHealth(), blaze.getMaxHealth() - 10.0F, "health after 10 damage");
            finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void latchliftOpensIronDoors(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        context.setBlockState(TARGET, Blocks.IRON_DOOR);
        context.setBlockState(TARGET.up(), Blocks.IRON_DOOR.getDefaultState().with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        castAt(context, player, SpellCatalog.LATCHLIFT, new Vec3d(1.5, 3.4, 5.5));
        context.runAtTick(12, () -> {
            context.expectBlockProperty(TARGET, DoorBlock.OPEN, true);
            finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void latchliftUnlocksChests(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.ASHWOOD);
        context.setBlockState(TARGET, Blocks.CHEST);
        ChestBlockEntity chest = context.getBlockEntity(TARGET);
        NbtCompound nbt = chest.createNbt(context.getWorld().getRegistryManager());
        nbt.putString("Lock", "a key nobody has");
        chest.read(nbt, context.getWorld().getRegistryManager());
        context.assertTrue(!chest.checkUnlocked(player), "the chest should start out locked");
        castAt(context, player, SpellCatalog.LATCHLIFT, new Vec3d(1.5, 2.5, 5.5));
        context.runAtTick(12, () -> {
            context.assertTrue(chest.checkUnlocked(player), "the chest should be unlocked");
            finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void theWandwrightsBoxHoldsAWandForItsOwner(TestContext context) {
        ServerPlayerEntity player = joinRange(context, WandKind.LODESTAR);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.WANDWRIGHTS_BOX));
        ItemStack wand = player.getMainHandStack().use(context.getWorld(), player, Hand.MAIN_HAND).getValue();
        WandBond bond = wand.get(ModComponents.WAND_BOND);
        context.assertTrue(bond != null && bond.owner().equals(player.getUuid()), "the wand should know its owner");
        context.assertEquals(WizardDataManager.get(player).boundWand().orElseThrow(), bond.wand(), "the wand its owner remembers");
        context.assertTrue(!wand.isOf(ModItems.WANDS.get(WandKind.LODESTAR)), "the Lodestar should not come out of a box");
        finish(context, player);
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
        finish(context, player);
    }
}
