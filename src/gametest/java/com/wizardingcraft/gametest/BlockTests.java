package com.wizardingcraft.gametest;

import com.wizardingcraft.block.BrazierBlock;
import com.wizardingcraft.block.FacingPropBlock;
import com.wizardingcraft.block.GaleballMastBlock;
import com.wizardingcraft.block.RunBlock;
import com.wizardingcraft.block.RunPart;
import com.wizardingcraft.entity.SeatEntity;
import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModBlocks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** How the furniture and the lights behave. */
public final class BlockTests implements FabricGameTest {
    private static final BlockPos MIDDLE = new BlockPos(3, 2, 3);

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void benchesJoinIntoOneAndComeApartAgain(TestContext context) {
        for (int x = 2; x <= 4; x++) {
            context.setBlockState(new BlockPos(x, 2, 3), ModBlocks.HALL_BENCH);
        }
        // The first one only learns of its neighbours through their updates.
        expectPart(context, 2, RunPart.LEFT);
        expectPart(context, 3, RunPart.MIDDLE);
        context.setBlockState(new BlockPos(2, 2, 3), Blocks.AIR);
        expectPart(context, 3, RunPart.LEFT);
        context.assertTrue(ModBlocks.HALL_BENCH.getDefaultState().with(RunBlock.PART, RunPart.LEFT).rotate(BlockRotation.CLOCKWISE_180)
                .get(RunBlock.PART) == RunPart.RIGHT, "half a turn should swap the ends");
        context.complete();
    }

    private static void expectPart(TestContext context, int x, RunPart part) {
        context.expectBlockProperty(new BlockPos(x, 2, 3), RunBlock.PART, part);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aBrazierCanBePutOutAndLitAgain(TestContext context) {
        context.setBlockState(MIDDLE, ModBlocks.BRASS_BRAZIER);
        ServerPlayerEntity player = TestPlayers.join(context);
        use(context, player, new ItemStack(Items.IRON_SHOVEL));
        context.expectBlockProperty(MIDDLE, BrazierBlock.LIT, false);
        context.assertEquals(context.getBlockState(MIDDLE).getLuminance(), 0, "light of a cold brazier");
        use(context, player, new ItemStack(Items.FLINT_AND_STEEL));
        context.expectBlockProperty(MIDDLE, BrazierBlock.LIT, true);
        context.assertEquals(player.getMainHandStack().getDamage(), 1, "wear on the flint and steel");
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bannersFallWithTheirWall(TestContext context) {
        BlockPos wall = MIDDLE.south();
        context.setBlockState(wall, Blocks.STONE);
        Block banner = ModBlocks.BANNERS.get(House.COMET);
        context.setBlockState(MIDDLE, banner.getDefaultState().with(FacingPropBlock.FACING, Direction.NORTH));
        context.expectBlock(banner, MIDDLE);
        context.setBlockState(wall, Blocks.AIR);
        context.expectBlock(Blocks.AIR, MIDDLE);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 40)
    public void aSeatHoldsOnePlayerAndGoesWithItsChair(TestContext context) {
        context.setBlockState(MIDDLE, ModBlocks.ARMCHAIRS.get(House.TIDE));
        ServerPlayerEntity first = TestPlayers.join(context);
        ServerPlayerEntity second = TestPlayers.join(context);
        use(context, first, ItemStack.EMPTY);
        use(context, second, ItemStack.EMPTY);
        context.assertTrue(first.getVehicle() instanceof SeatEntity, "the first player should sit");
        context.assertFalse(second.hasVehicle(), "there is only room for one");
        context.setBlockState(MIDDLE, Blocks.AIR);
        context.waitAndRun(5, () -> {
            context.assertFalse(first.hasVehicle(), "nobody can sit on a chair that is gone");
            TestPlayers.leave(first);
            TestPlayers.leave(second);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void onlyTheLowestMastHasAFoot(TestContext context) {
        context.setBlockState(MIDDLE, ModBlocks.GALEBALL_MAST.getDefaultState().with(GaleballMastBlock.BASE, true));
        context.setBlockState(MIDDLE.up(), ModBlocks.GALEBALL_MAST.getDefaultState());
        context.expectBlockProperty(MIDDLE, GaleballMastBlock.BASE, true);
        context.expectBlockProperty(MIDDLE.up(), GaleballMastBlock.BASE, false);
        context.assertTrue(context.getBlockState(MIDDLE).contains(GaleballMastBlock.BASE)
                && !context.getBlockState(MIDDLE).contains(Properties.HORIZONTAL_FACING), "a mast looks the same from all sides");
        context.complete();
    }

    private static void use(TestContext context, ServerPlayerEntity player, ItemStack stack) {
        player.setStackInHand(Hand.MAIN_HAND, stack);
        BlockPos pos = context.getAbsolutePos(MIDDLE);
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false);
        player.interactionManager.interactBlock(player, context.getWorld(), player.getMainHandStack(), Hand.MAIN_HAND, hit);
    }
}
