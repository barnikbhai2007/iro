package com.wizardingcraft.gametest;

import com.wizardingcraft.block.BrazierBlock;
import com.wizardingcraft.block.TidewellBlock;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.item.artifact.EbbMemory;
import com.wizardingcraft.item.artifact.EbbglassItem;
import com.wizardingcraft.item.artifact.FogweaveMantleItem;
import com.wizardingcraft.item.artifact.GlimjarItem;
import com.wizardingcraft.light.CaughtLight;
import com.wizardingcraft.light.Lamps;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.travel.SkerryWell;
import com.wizardingcraft.travel.Tidewell;
import com.wizardingcraft.travel.TidewellNetwork;
import com.wizardingcraft.travel.TidewellTravelService;
import com.wizardingcraft.travel.Tidewells;
import com.wizardingcraft.world.SkerryRealm;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.CandleBlock;
import net.minecraft.block.WallTorchBlock;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** The Fogweave Mantle, the Ebbglass, the Glimjar, and moonsalt in a tidewell. */
public class ArtifactTests implements FabricGameTest {
    private static ItemStack hold(ServerPlayerEntity player, Item item) {
        ItemStack stack = new ItemStack(item);
        player.setStackInHand(Hand.MAIN_HAND, stack);
        return stack;
    }

    private static void useItem(ServerPlayerEntity player) {
        player.interactionManager.interactItem(player, player.getServerWorld(), player.getMainHandStack(), Hand.MAIN_HAND);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void theMantleHidesFromMonsters(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        MobEntity husk = context.spawnMob(EntityType.HUSK, SpellRange.TARGET);
        husk.setTarget(player);
        context.runAtTick(5, () -> {
            hold(player, ModItems.FOGWEAVE_MANTLE);
            useItem(player);
            context.assertTrue(player.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItems.FOGWEAVE_MANTLE), "using the mantle should put it on");
            context.assertTrue(FogweaveMantleItem.hides(player) && player.isInvisible(), "the wearer should be hidden");
            // Players of tests do not tick by themselves, and that is when the game looks what somebody has put on.
            player.playerTick();
        });
        context.runAtTick(6, () -> context.addInstantFinalTask(() -> {
            // It may well have found a player of the test next door by now.
            context.assertTrue(husk.getTarget() != player && !husk.canTarget(player), "the husk should have lost the player");
            player.equipStack(EquipmentSlot.CHEST, ItemStack.EMPTY);
            context.assertTrue(!player.isInvisible() && husk.canTarget(player), "without the mantle everybody sees the player");
            TestPlayers.leave(player);
        }));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 300)
    public void theEbbglassTakesBackFiveSeconds(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        Vec3d before = player.getPos();
        context.runAtTick(EbbMemory.TICKS + 20, () -> {
            Vec3d after = before.add(4.0, 1.0, 3.0);
            player.refreshPositionAndAngles(after.x, after.y, after.z, 90.0F, 0.0F);
            player.setHealth(6.0F);
            WizardDataManager.update(player, data -> data.withMana(3.0F));
        });
        context.runAtTick(EbbMemory.TICKS + 60, () -> {
            hold(player, ModItems.EBBGLASS);
            useItem(player);
            context.assertTrue(player.getPos().distanceTo(before) < 0.01, "place after turning the glass: " + player.getPos() + " instead of " + before);
            context.assertEquals(player.getHealth(), 20.0F, "health after turning the glass");
            context.assertTrue(WizardDataManager.get(player).mana() > 90.0F, "mana after turning the glass");
            context.assertTrue(player.getItemCooldownManager().isCoolingDown(ModItems.EBBGLASS), "the glass should rest for " + EbbglassItem.COOLDOWN_TICKS + " ticks");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void theGlimjarTakesAndGivesBackTheLight(TestContext context) {
        BlockPos torch = new BlockPos(2, 2, 4);
        BlockPos lantern = new BlockPos(4, 2, 4);
        BlockPos candle = new BlockPos(5, 2, 2);
        BlockPos brazier = new BlockPos(2, 2, 6);
        List<BlockPos> lamps = List.of(torch, lantern, candle, brazier);
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        context.setBlockState(torch, Blocks.TORCH);
        context.setBlockState(lantern, Blocks.LANTERN);
        context.setBlockState(candle, Blocks.CANDLE.getDefaultState().with(CandleBlock.LIT, true));
        context.setBlockState(brazier, ModBlocks.BRASS_BRAZIER.getDefaultState().with(BrazierBlock.LIT, true));
        hold(player, ModItems.GLIMJAR);
        useItem(player);
        context.runAtTick(30, () -> {
            for (BlockPos lamp : lamps) {
                context.assertEquals(context.getBlockState(lamp).getLuminance(), 0, "light of the lamp at " + lamp.toShortString());
            }
            CaughtLight caught = player.getMainHandStack().get(ModComponents.CAUGHT_LIGHT);
            context.assertTrue(GlimjarItem.isFull(player.getMainHandStack()) && caught != null && caught.lamps().size() == lamps.size(), "the jar should hold four lights: " + caught);
        });
        context.runAtTick(50, () -> {
            // The clock for this only runs for players with a client.
            player.getItemCooldownManager().remove(ModItems.GLIMJAR);
            useItem(player);
        });
        context.runAtTick(80, () -> {
            context.assertTrue(!GlimjarItem.isFull(player.getMainHandStack()), "the jar should be empty again");
            context.assertTrue(context.getBlockState(torch).isOf(Blocks.TORCH), "the torch should burn again");
            context.assertTrue(context.getBlockState(lantern).isOf(Blocks.LANTERN), "the lantern should burn again");
            context.assertTrue(context.getBlockState(candle).get(CandleBlock.LIT), "the candle should burn again");
            context.assertTrue(context.getBlockState(brazier).get(BrazierBlock.LIT), "the brazier should burn again");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void farFromHomeTheLightFloats(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        BlockPos far = context.getAbsolutePos(BlockPos.ORIGIN).add(500, 0, 0);
        hold(player, ModItems.GLIMJAR).set(ModComponents.CAUGHT_LIGHT, new CaughtLight(context.getWorld().getRegistryKey(), List.of(far, far.east(2), far.east(4))));
        useItem(player);
        context.runAtTick(40, () -> {
            int orbs = 0;
            for (BlockPos pos : BlockPos.iterateOutwards(player.getBlockPos(), 8, 8, 8)) {
                orbs += context.getWorld().getBlockState(pos).isOf(ModBlocks.GLIMLIGHT) ? 1 : 0;
            }
            context.assertEquals(orbs, 3, "floating lights");
            context.assertTrue(!GlimjarItem.isFull(player.getMainHandStack()), "the jar should be empty");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aPutOutLampKnowsWhatItWas(TestContext context) {
        BlockPos wall = new BlockPos(3, 2, 3);
        context.setBlockState(wall.north(), Blocks.STONE);
        context.setBlockState(wall, Blocks.WALL_TORCH.getDefaultState().with(WallTorchBlock.FACING, Direction.SOUTH));
        BlockPos at = context.getAbsolutePos(wall);
        ServerWorld world = context.getWorld();
        context.assertTrue(Lamps.burns(world.getBlockState(at)), "a torch burns");
        context.assertTrue(Lamps.putOut(world, at), "a torch can be put out");
        context.assertTrue(Lamps.isOut(world.getBlockState(at)), "it should be out now");
        context.assertTrue(!Lamps.putOut(world, at), "it cannot be put out twice");
        context.assertTrue(Lamps.rekindle(world, at), "it can be lit again");
        context.assertEquals(world.getBlockState(at).get(WallTorchBlock.FACING), Direction.SOUTH, "side of the wall it hangs on");
        context.assertTrue(!Lamps.burns(Blocks.CANDLE.getDefaultState()), "a cold candle does not burn");
        context.assertTrue(!Lamps.burns(Blocks.LAVA.getDefaultState()), "lava is not a lamp");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void moonsaltOpensTheWayToOtherWells(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        ServerWorld world = context.getWorld();
        BlockPos hereAt = new BlockPos(2, 2, 2);
        BlockPos thereAt = new BlockPos(5, 2, 5);
        context.setBlockState(hereAt, ModBlocks.TIDEWELL);
        context.setBlockState(thereAt, ModBlocks.TIDEWELL);
        BlockPos pool = context.getAbsolutePos(hereAt);
        Tidewell there = Tidewells.at(world, context.getAbsolutePos(thereAt));
        Tidewells.rename(world, there.pool(), "Far Side");
        context.assertEquals(Tidewells.at(world, there.pool()).name(), "Far Side", "name after a name tag");
        WizardDataManager.update(player, data -> data.withTidewell(there.id()));

        ItemStack salt = new ItemStack(ModItems.MOONSALT, 2);
        player.setStackInHand(Hand.MAIN_HAND, salt);
        player.interactionManager.interactBlock(player, world, salt, Hand.MAIN_HAND, new BlockHitResult(pool.toCenterPos(), Direction.UP, pool, false));
        context.assertTrue(world.getBlockState(pool).get(TidewellBlock.LIT), "moonsalt should light the well");
        context.assertEquals(player.getMainHandStack().getCount(), 1, "moonsalt left");

        context.runAtTick(5, () -> {
            Vec3d inside = Vec3d.ofBottomCenter(pool).add(0.0, 0.1, 0.0);
            player.refreshPositionAndAngles(inside.x, inside.y, inside.z, 0.0F, 0.0F);
            // What a client's first step would do.
            player.move(MovementType.PLAYER, new Vec3d(0.0, 0.01, 0.0));
        });
        context.runAtTick(15, () -> {
            context.assertTrue(WizardDataManager.get(player).knownTidewells().contains(Tidewells.at(world, pool).id()), "stepping in should teach the well");
            TidewellTravelService.travel(player, there.id());
            context.assertTrue(player.getPos().distanceTo(Vec3d.ofBottomCenter(there.arrival())) < 0.1, "place after the journey: " + player.getPos());
            TidewellNetwork.get(world.getServer()).remove(there.id());
            TidewellNetwork.get(world.getServer()).remove(Tidewells.at(world, pool).id());
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1200)
    public void everyWellOfTheSkerryStandsWhereTheChartSays(TestContext context) {
        ServerWorld skerry = context.getWorld().getServer().getWorld(SkerryRealm.WORLD);
        SkerryWell[] wells = SkerryWell.values();
        for (SkerryWell well : wells) {
            skerry.setChunkForced(well.pool().getX() >> 4, well.pool().getZ() >> 4, true);
            skerry.setChunkForced(well.arrival().getX() >> 4, well.arrival().getZ() >> 4, true);
        }
        TidewellNetwork network = TidewellNetwork.get(skerry.getServer());
        context.addInstantFinalTask(() -> {
            for (SkerryWell well : wells) {
                context.assertTrue(skerry.getChunkManager().isTickingFutureReady(new ChunkPos(well.pool()).toLong())
                        && skerry.getChunkManager().isTickingFutureReady(new ChunkPos(well.arrival()).toLong()), "the land around " + well + " is still being made");
            }
            for (SkerryWell well : wells) {
                context.assertTrue(skerry.getBlockState(well.pool()).isOf(ModBlocks.TIDEWELL), "there is " + skerry.getBlockState(well.pool()) + " where " + well + " should be");
                EntityDimensions body = EntityType.PLAYER.getDimensions();
                Vec3d arrival = network.find(well.id()).orElseThrow().arrivalPos();
                context.assertTrue(skerry.isSpaceEmpty(body.getBoxAt(arrival.add(0.0, 0.1, 0.0))), "no room to arrive at " + well + ": " + skerry.getBlockState(well.arrival()));
                context.assertTrue(!skerry.isSpaceEmpty(body.getBoxAt(arrival.add(0.0, -0.6, 0.0))), "nothing to stand on at " + well);
            }
            for (SkerryWell well : wells) {
                skerry.setChunkForced(well.pool().getX() >> 4, well.pool().getZ() >> 4, false);
                skerry.setChunkForced(well.arrival().getX() >> 4, well.arrival().getZ() >> 4, false);
            }
        });
    }
}
