package com.wizardingcraft.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.wizardingcraft.block.FacingPropBlock;
import com.wizardingcraft.block.HouseDoorBlock;
import com.wizardingcraft.block.Latched;
import com.wizardingcraft.clockwork.StairMotion;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.entity.keeper.KeeperEntity;
import com.wizardingcraft.entity.keeper.KeeperRole;
import com.wizardingcraft.galeball.GaleballFields;
import com.wizardingcraft.house.House;
import com.wizardingcraft.house.HouseClothes;
import com.wizardingcraft.house.HousePerks;
import com.wizardingcraft.house.HousePointsState;
import com.wizardingcraft.house.HouseStandings;
import com.wizardingcraft.registry.ModAttributes;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.travel.TidegateTravel;
import com.wizardingcraft.world.SkerryRealm;
import com.wizardingcraft.world.academy.AcademyPlan;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Constructions;
import com.wizardingcraft.world.realm.SkerryTerrain;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.village.TradeOffer;
import net.minecraft.world.TeleportTarget;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/** The academy and its market, the Skerry, and what the Houses do for their members. */
public final class AcademyTests implements FabricGameTest {
    /** Large buildings go up one after the other. */
    private static final String BUILDING = "academy";
    private static final String TRAVEL = "skerry";
    private static final AtomicInteger PLACES = new AtomicInteger();
    private static final float EXACT = 0.01F;

    /** A place in the air that no other test uses, with its surroundings loaded. */
    private static BlockPos place(TestContext context, int chunks) {
        BlockPos middle = new BlockPos(-6000 - 600 * PLACES.getAndIncrement(), 100, 6000);
        load(context.getWorld(), new ChunkPos(middle), chunks, true);
        return middle;
    }

    private static void load(ServerWorld world, ChunkPos middle, int chunks, boolean loaded) {
        for (int x = -chunks; x <= chunks; x++) {
            for (int z = -chunks; z <= chunks; z++) {
                world.setChunkForced(middle.x + x, middle.z + z, loaded);
            }
        }
    }

    private static ServerPlayerEntity memberOf(TestContext context, House house) {
        ServerPlayerEntity player = TestPlayers.join(context);
        WizardDataManager.update(player, data -> data.withHouse(house));
        HousePerks.refresh(player);
        return player;
    }

    private static ServerPlayerEntity memberAt(TestContext context, House house, Vec3d pos) {
        ServerPlayerEntity player = memberOf(context, house);
        player.teleport(context.getWorld(), pos.x, pos.y, pos.z, 0.0F, 0.0F);
        player.setNoGravity(true);
        return player;
    }

    private static int run(ServerPlayerEntity player, String command) {
        try {
            return player.server.getCommandManager().getDispatcher().execute(command, player.getCommandSource().withLevel(2));
        } catch (CommandSyntaxException e) {
            throw new GameTestException(command + ": " + e.getMessage());
        }
    }

    // What Houses do.

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void eachHouseHasAGiftForItsMembers(TestContext context) {
        ServerPlayerEntity kiln = memberOf(context, House.KILN);
        ServerPlayerEntity briar = memberOf(context, House.BRIAR);
        ServerPlayerEntity comet = memberOf(context, House.COMET);
        ServerPlayerEntity tide = memberOf(context, House.TIDE);
        DamageSource spell = ModDamageTypes.source(ModDamageTypes.BOLT, kiln, kiln);

        assertClose(context, HousePerks.adjustDamage(briar, spell, 10.0F), 11.5F, "spell damage of Kiln");
        assertClose(context, HousePerks.adjustDamage(tide, tide.getDamageSources().generic(), 10.0F), 8.0F, "damage to Tide");
        assertClose(context, (float) (comet.getAttributeValue(ModAttributes.MAX_MANA) - briar.getAttributeValue(ModAttributes.MAX_MANA)), 30.0F, "extra mana of Comet");
        assertClose(context, (float) (comet.getAttributeValue(ModAttributes.MANA_REGENERATION) / briar.getAttributeValue(ModAttributes.MANA_REGENERATION)), 1.2F,
                "mana regeneration of Comet");

        StatusEffectInstance brew = new StatusEffectInstance(StatusEffects.SPEED, 1000);
        briar.addStatusEffect(new StatusEffectInstance(brew));
        comet.addStatusEffect(new StatusEffectInstance(brew));
        context.assertEquals(briar.getStatusEffect(StatusEffects.SPEED).getDuration(), 1200, "how long a brew lasts in Briar");
        context.assertEquals(comet.getStatusEffect(StatusEffects.SPEED).getDuration(), 1000, "how long a brew lasts elsewhere");
        context.assertFalse(tide.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 200)), "poison took hold in Tide");
        context.assertFalse(tide.addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 200)), "hunger took hold in Tide");
        context.assertTrue(kiln.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 200)), "poison did nothing in Kiln");

        // Two more hearts, but only when it gets tight.
        context.assertEquals(kiln.getAttributeValue(EntityAttributes.GENERIC_MAX_HEALTH), 20.0, "health of Kiln");
        kiln.setHealth(8.0F);
        context.runAtTick(40, () -> {
            context.assertEquals(kiln.getAttributeValue(EntityAttributes.GENERIC_MAX_HEALTH), 24.0, "health of Kiln in need");
            List.of(kiln, briar, comet, tide).forEach(TestPlayers::leave);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void robesHoldFiftyMana(TestContext context) {
        ServerPlayerEntity player = memberOf(context, House.TIDE);
        player.playerTick();
        double before = player.getAttributeValue(ModAttributes.MAX_MANA);
        HouseClothes.dress(player, House.TIDE);
        player.playerTick();
        assertClose(context, (float) (player.getAttributeValue(ModAttributes.MAX_MANA) - before), 50.0F, "mana of a full set of robes");
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = TRAVEL)
    public void commandsSetHousesAndPoints(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        run(player, "wiz house set comet");
        context.assertEquals(WizardDataManager.get(player).house(), Optional.of(House.COMET), "House after the command");

        HousePointsState points = HousePointsState.get(player.server);
        Map<House, Integer> before = points.totals();
        run(player, "wiz house points briar set 700");
        context.assertEquals(run(player, "wiz house points briar add 55"), 755, "points after adding some");
        context.assertEquals(points.total(House.BRIAR), 755, "points of Briar");
        run(player, "wiz house points tide set 756");
        context.assertEquals(HouseStandings.ranking(points).getFirst(), House.TIDE, "the leading House");
        before.forEach((house, total) -> HousePointsState.set(player.server, house, total));
        TestPlayers.leave(player);
        context.complete();
    }

    // Doors and stairs.

    private static BlockPos buildDoor(ServerWorld world, House house, BlockPos middle) {
        Blueprint plan = new Blueprint();
        HouseDoorBlock.draw(plan, ModBlocks.HOUSE_DOORS.get(house), 0, 0, 0, Direction.NORTH);
        BlockPos[] found = {middle};
        plan.eachBlock((pos, state) -> {
            world.setBlockState(middle.add(pos), state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            if (state.get(HouseDoorBlock.PART) == HouseDoorBlock.MIDDLE) {
                found[0] = middle.add(pos);
            }
        });
        return found[0];
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void doorsOpenForTheirHouseAndForLatchlift(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos place = place(context, 2);
        BlockPos door = buildDoor(world, House.KILN, place);
        ServerPlayerEntity stranger = memberAt(context, House.TIDE, Vec3d.ofCenter(door).add(0.0, -1.0, -2.0));
        ServerPlayerEntity member = memberAt(context, House.KILN, Vec3d.ofCenter(door).add(0.0, -1.0, -30.0));

        context.runAtTick(60, () -> {
            context.assertFalse(world.getBlockState(door).get(HouseDoorBlock.OPEN), "the door opened for a stranger");
            Vec3d before = Vec3d.ofCenter(door).add(0.0, -1.0, -2.0);
            member.teleport(world, before.x, before.y, before.z, 0.0F, 0.0F);
        });
        context.runAtTick(100, () -> {
            context.assertTrue(world.getBlockState(door).get(HouseDoorBlock.OPEN), "the door stayed closed for a member");
            context.assertTrue(world.getBlockState(door).getCollisionShape(world, door).isEmpty(), "one cannot walk through the open door");
            TestPlayers.leave(member);
        });
        context.runAtTick(160, () -> {
            BlockState state = world.getBlockState(door);
            context.assertFalse(state.get(HouseDoorBlock.OPEN), "the door did not close behind the member");
            ((Latched) state.getBlock()).lift(stranger, world, door, state);
        });
        context.runAtTick(180, () -> {
            context.assertTrue(world.getBlockState(door).get(HouseDoorBlock.OPEN), "Latchlift did not open the door");
            TestPlayers.leave(stranger);
            load(world, new ChunkPos(place), 2, false);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1300)
    public void stairsCarryWhoeverStandsOnThem(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos place = place(context, 2);
        world.setBlockState(place, ModBlocks.CLOCKWORK_STAIR.getDefaultState().with(FacingPropBlock.FACING, Direction.NORTH));
        Vec3d foot = Vec3d.ofBottomCenter(place);
        ArmorStandEntity[] rider = {null};
        double[] start = {0.0};
        context.runAtEveryTick(() -> {
            long time = world.getTime();
            int cycle = Math.floorMod(time, StairMotion.CYCLE_TICKS);
            double bearing = StairMotion.bearing(1, time);
            if (rider[0] == null) {
                if (cycle > 20 && cycle < 200) {
                    double out = 6.0;
                    double angle = Math.toRadians(bearing);
                    rider[0] = new ArmorStandEntity(world, foot.x + out * Math.sin(angle), foot.y + StairMotion.floor(1, out) + 0.4, foot.z - out * Math.cos(angle));
                    world.spawnEntity(rider[0]);
                    start[0] = bearing;
                }
                return;
            }
            Vec3d at = rider[0].getPos().subtract(foot);
            StairMotion.Spot spot = StairMotion.spot(1, bearing, at.x, at.z);
            context.assertTrue(Math.abs(spot.across()) < 0.5 && at.y > spot.floor() - 0.1 && at.y < spot.floor() + 0.6, "it fell off: " + spot + " at height " + at.y);
            if (Math.abs(MathHelper.wrapDegrees(bearing - start[0])) > 119.0 && cycle < 200 && cycle > 20) {
                rider[0].discard();
                world.removeBlock(place, false);
                load(world, new ChunkPos(place), 2, false);
                context.complete();
            }
        });
    }

    // Buildings.

    /** Everything has to look as if somebody had built it by hand: fences that join up, nothing on a wall that is not there. */
    private static void lookOver(TestContext context, ServerWorld world, BlockPos from, BlockPos to, BlockPos origin) {
        Map<Block, List<String>> odd = new LinkedHashMap<>();
        for (BlockPos pos : BlockPos.iterate(from, to)) {
            BlockState state = world.getBlockState(pos);
            if (!state.isAir() && !state.isOf(Blocks.WATER)) {
                BlockState fitting = Block.postProcessState(state, world, pos);
                if (fitting != state) {
                    odd.computeIfAbsent(state.getBlock(), block -> new ArrayList<>())
                            .add(state + " at " + pos.subtract(origin).toShortString() + " would be " + fitting + " on " + world.getBlockState(pos.down()));
                }
            }
        }
        context.assertTrue(odd.isEmpty(), "blocks that do not fit their neighbours: " + odd.values().stream()
                .map(those -> those.size() + " like " + those.getFirst()).collect(Collectors.joining("; ")));
    }

    private static void riseAndLookOver(TestContext context, String name, int chunks, Box around, Map<EntityType<?>, Integer> residents) {
        ServerWorld world = context.getWorld();
        BlockPos place = place(context, chunks).withY(-60);
        ServerPlayerEntity player = memberAt(context, House.BRIAR, Vec3d.ofBottomCenter(place));
        context.assertEquals(run(player, "wiz spawn " + name), 1, "result of the command");
        context.assertTrue(Constructions.isBusy(), "nothing is being built");
        boolean[] done = {false};
        context.runAtEveryTick(() -> {
            if (Constructions.isBusy() || done[0]) {
                return;
            }
            done[0] = true;
            Box built = around.offset(Vec3d.of(place));
            residents.forEach((type, count) -> context.assertEquals(world.getEntitiesByType(type, built, entity -> true).size(), count, "how many live there: " + type));
            context.assertTrue(player.getPos().squaredDistanceTo(Vec3d.of(place)) > 25.0, "the builder was not taken there");
            lookOver(context, world, BlockPos.ofFloored(built.minX, built.minY, built.minZ), BlockPos.ofFloored(built.maxX, built.maxY, built.maxZ), place);
            world.getEntitiesByClass(Entity.class, built, entity -> !(entity instanceof ServerPlayerEntity)).forEach(Entity::discard);
            TestPlayers.leave(player);
            load(world, new ChunkPos(place), chunks, false);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = BUILDING, tickLimit = 3000)
    public void theMarketRisesOutOfTheGround(TestContext context) {
        riseAndLookOver(context, "market", 7, new Box(-26.0, -3.0, 0.0, 26.0, 34.0, 78.0),
                Map.of(ModEntities.MAREN_OAKE, 1, ModEntities.YSOLDE_GANNET, 1));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "great_" + BUILDING, tickLimit = 6000)
    public void theAcademyRisesOutOfTheGround(TestContext context) {
        riseAndLookOver(context, "academy", 13, new Box(-52.0, -3.0, 6.0, 52.0, 90.0, 200.0), Map.of(ModEntities.TOBIAH_FENN, 1));
    }

    // Travel.

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void aFerryTokenOpensATidegate(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos foot = place(context, 1);
        for (int x = 0; x <= 3; x++) {
            for (int y = 0; y <= 4; y++) {
                if (x == 0 || x == 3 || y == 0 || y == 4) {
                    world.setBlockState(foot.add(x, y, 0), ModBlocks.TIDEGATE_STONE.getDefaultState());
                }
            }
        }
        ServerPlayerEntity player = memberAt(context, House.COMET, Vec3d.ofCenter(foot).add(1.5, 1.0, -2.0));
        ItemStack token = new ItemStack(ModItems.FERRY_TOKEN, 2);
        player.setStackInHand(Hand.MAIN_HAND, token);
        ActionResult result = token.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(foot.add(1, 0, 0)), Direction.UP, foot.add(1, 0, 0), false)));
        context.assertEquals(result, ActionResult.SUCCESS, "what came of the token");
        context.assertEquals(token.getCount(), 1, "tokens left");
        for (BlockPos pos : BlockPos.iterate(foot.add(1, 1, 0), foot.add(2, 3, 0))) {
            context.assertTrue(world.getBlockState(pos).isOf(ModBlocks.TIDEGATE_VEIL), "no veil at " + pos.subtract(foot));
        }
        TeleportTarget across = TidegateTravel.across(world, player);
        context.assertTrue(across != null && across.world().getRegistryKey().equals(SkerryRealm.WORLD), "the veil does not lead to the Skerry");

        world.breakBlock(foot.add(0, 2, 0), false);
        context.runAtTick(5, () -> {
            context.assertTrue(world.getBlockState(foot.add(1, 2, 0)).isAir(), "the veil holds without its frame");
            TestPlayers.leave(player);
            load(world, new ChunkPos(foot), 1, false);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, batchId = TRAVEL, tickLimit = 4000)
    public void theSkerryIsThereAndEverybodyIsHome(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        Vec3d before = player.getPos();
        ServerWorld skerry = player.server.getWorld(SkerryRealm.WORLD);
        context.assertTrue(skerry != null, "there is no Skerry");
        context.assertTrue(GaleballFields.get(skerry).all().contains(SkerryRealm.FIELD), "nobody knows the field of the Skerry");
        run(player, "wiz tp market");
        context.assertTrue(player.getServerWorld() == skerry, "the player is still at home");
        context.assertTrue(player.getPos().isInRange(SkerryRealm.Place.MARKET.pos(), 1.0), "the player came out at " + player.getPos());

        ChunkPos market = new ChunkPos(SkerryRealm.MARKET);
        load(skerry, market, 4, true);
        Box street = Box.of(Vec3d.of(SkerryRealm.MARKET), 60.0, 40.0, 80.0);
        boolean[] done = {false};
        context.runAtEveryTick(() -> {
            if (done[0] || skerry.getEntitiesByType(ModEntities.MAREN_OAKE, street, KeeperEntity::isAlive).size() != 1
                    || skerry.getEntitiesByType(ModEntities.YSOLDE_GANNET, street, KeeperEntity::isAlive).size() != 1) {
                return;
            }
            done[0] = true;
            run(player, "wiz tp home");
            context.assertTrue(player.getServerWorld() == context.getWorld(), "the player is still away");
            context.assertTrue(player.getPos().isInRange(before, 2.0), "the player came home to " + player.getPos() + " instead of " + before);
            TestPlayers.leave(player);
            load(skerry, market, 4, false);
            context.complete();
        });
    }

    /** What stands in the Skerry joins up as if somebody had built it by hand, although each chunk was made by itself. */
    @GameTest(templateName = EMPTY_STRUCTURE, batchId = "wide_" + TRAVEL, tickLimit = 8000)
    public void theSkerryIsMadeWithoutSeams(TestContext context) {
        ServerWorld skerry = context.getWorld().getServer().getWorld(SkerryRealm.WORLD);
        List<ChunkPos> middles = List.of(new ChunkPos(SkerryRealm.ACADEMY), new ChunkPos(SkerryRealm.ACADEMY.add(0, 0, 60)), new ChunkPos(SkerryRealm.MARKET),
                new ChunkPos(SkerryRealm.FIELD.center()), new ChunkPos(SkerryTerrain.landing(-105, 60)));
        int reach = 3;
        middles.forEach(middle -> load(skerry, middle, reach + 1, true));
        boolean[] done = {false};
        context.runAtEveryTick(() -> {
            if (done[0] || context.getTick() % 20 != 0 || !middles.stream().allMatch(middle -> isReady(skerry, middle, reach + 1))) {
                return;
            }
            done[0] = true;
            for (ChunkPos middle : middles) {
                lookOver(context, skerry, new BlockPos(middle.getStartX() - reach * 16, 40, middle.getStartZ() - reach * 16),
                        new BlockPos(middle.getEndX() + reach * 16, 160, middle.getEndZ() + reach * 16), BlockPos.ORIGIN);
            }
            BlockPos stair = SkerryRealm.ACADEMY.add(AcademyPlan.STAIR);
            context.assertTrue(skerry.getBlockState(stair).isOf(ModBlocks.CLOCKWORK_STAIR), "there is no Clockwork Stair at " + stair.toShortString());
            middles.forEach(middle -> load(skerry, middle, reach + 1, false));
            context.complete();
        });
    }

    private static boolean isReady(ServerWorld world, ChunkPos middle, int chunks) {
        for (int x = -chunks; x <= chunks; x++) {
            for (int z = -chunks; z <= chunks; z++) {
                if (!world.getChunkManager().isTickingFutureReady(ChunkPos.toLong(middle.x + x, middle.z + z))) {
                    return false;
                }
            }
        }
        return true;
    }

    // Trade.

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void keepersSellWhatCanBePaidFor(TestContext context) {
        for (KeeperRole role : KeeperRole.values()) {
            List<TradeOffer> offers = role.offers();
            context.assertTrue(offers.size() > 6, role + " has almost nothing to offer");
            boolean buysGlims = false;
            for (TradeOffer offer : offers) {
                context.assertFalse(offer.getSellItem().isEmpty(), role + " sells nothing for " + offer.getOriginalFirstBuyItem());
                context.assertFalse(offer.isDisabled(), role + " has sold out " + offer.getSellItem());
                ItemStack first = offer.getDisplayedFirstBuyItem();
                context.assertTrue(first.getCount() > 0 && first.getCount() <= first.getMaxCount(), role + " asks for " + first);
                buysGlims |= offer.getSellItem().isOf(ModItems.GLIM);
            }
            context.assertTrue(buysGlims, "one cannot get Glims from " + role);
        }
        KeeperEntity maren = context.spawnEntity(ModEntities.MAREN_OAKE, new BlockPos(3, 2, 3));
        context.assertFalse(maren.damage(context.getWorld().getDamageSources().generic(), 50.0F), "a keeper can be hurt");
        context.complete();
    }

    private static void assertClose(TestContext context, float value, float expected, String what) {
        context.assertTrue(Math.abs(value - expected) < EXACT, what + " should be " + expected + " but is " + value);
    }
}
