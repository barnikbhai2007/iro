package com.wizardingcraft.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.entity.galeball.BallEntity;
import com.wizardingcraft.entity.galeball.CinderEntity;
import com.wizardingcraft.entity.galeball.FlyerEntity;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import com.wizardingcraft.entity.galeball.ThunderheadEntity;
import com.wizardingcraft.entity.galeball.ThunderheadEntity.Mood;
import com.wizardingcraft.galeball.Carrying;
import com.wizardingcraft.galeball.GaleballField;
import com.wizardingcraft.galeball.GaleballFields;
import com.wizardingcraft.galeball.GaleballMatch;
import com.wizardingcraft.galeball.Gate;
import com.wizardingcraft.galeball.GateKind;
import com.wizardingcraft.galeball.MatchPhase;
import com.wizardingcraft.galeball.Matches;
import com.wizardingcraft.galeball.Position;
import com.wizardingcraft.galeball.Team;
import com.wizardingcraft.house.House;
import com.wizardingcraft.house.HousePointsState;
import com.wizardingcraft.item.StormPaddleItem;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SpellCatalog;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/** The balls, the rules of a match, the computer players, and the field with its bells. */
public final class GaleballTests implements FabricGameTest {
    private static final int LOADED = 5;
    private static final AtomicInteger PLACES = new AtomicInteger();

    // Places to play, far away from each other and from all other tests.

    /** A field that nobody built, somewhere in the sky. The rules do not need any blocks. */
    private static GaleballField skyField(TestContext context) {
        int number = PLACES.getAndIncrement();
        GaleballField field = new GaleballField(new BlockPos(5000 + 500 * number, 100, 5000), number % 2 == 0 ? Direction.Axis.X : Direction.Axis.Z);
        load(context.getWorld(), field.center(), true);
        return field;
    }

    private static void load(ServerWorld world, BlockPos middle, boolean loaded) {
        ChunkPos center = new ChunkPos(middle);
        for (int x = -LOADED; x <= LOADED; x++) {
            for (int z = -LOADED; z <= LOADED; z++) {
                world.setChunkForced(center.x + x, center.z + z, loaded);
            }
        }
    }

    private static ServerPlayerEntity memberOf(TestContext context, House house) {
        ServerPlayerEntity player = TestPlayers.join(context);
        WizardDataManager.update(player, data -> data.withHouse(house));
        return player;
    }

    private static BroomEntity broomAt(ServerWorld world, Vec3d pos) {
        BroomEntity broom = new BroomEntity(ModEntities.BROOM, world);
        broom.setKind(BroomKind.STORMPETREL);
        broom.setPosition(pos);
        world.spawnEntity(broom);
        return broom;
    }

    /** Puts a player on a broom in the air. */
    private static ServerPlayerEntity flyerAt(TestContext context, Vec3d pos) {
        ServerPlayerEntity player = TestPlayers.join(context);
        player.teleport(context.getWorld(), pos.x, pos.y, pos.z, 0.0F, 0.0F);
        broomAt(context.getWorld(), pos).carry(player);
        return player;
    }

    private static <T extends BallEntity> T letGo(TestContext context, T ball, Vec3d pos) {
        ball.setPosition(pos);
        context.getWorld().spawnEntity(ball);
        return ball;
    }

    private static void finish(TestContext context, GaleballField field, ServerPlayerEntity... players) {
        ServerWorld world = context.getWorld();
        Matches.on(world, field).ifPresent(GaleballMatch::close);
        for (ServerPlayerEntity player : players) {
            player.stopRiding();
            TestPlayers.leave(player);
        }
        world.getEntitiesByClass(Entity.class, field.surroundings(), entity -> !(entity instanceof ServerPlayerEntity)).forEach(Entity::discard);
        load(world, field.center(), false);
        context.complete();
    }

    /** Sends a ball through a gate from the front. */
    private static void shoot(BallEntity ball, Gate gate) {
        Vec3d from = gate.middle().subtract(gate.outwards());
        ball.setPosition(from.x, from.y - ball.getHeight() / 2.0, from.z);
        ball.setVelocity(gate.outwards().multiply(1.6));
    }

    // The Cinder.

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void whoeverTheCinderHitsHasIt(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        player.getInventory().setStack(0, new ItemStack(Items.APPLE));
        CinderEntity ball = CinderEntity.release(context.getWorld(), player.getEyePos().add(0.0, 0.2, 4.0), new Vec3d(0.0, 0.1, -0.7), new ItemStack(ModItems.CINDER), null);
        context.runAtTick(12, () -> {
            context.assertTrue(ball.isRemoved() && Carrying.has(player), "the player should have caught it");
            context.assertTrue(player.getMainHandStack().isOf(ModItems.CINDER), "it should be in the hand");
            player.setCurrentHand(Hand.MAIN_HAND);
            player.getMainHandStack().onStoppedUsing(context.getWorld(), player, player.getMainHandStack().getMaxUseTime(player) - 24);
            context.assertFalse(Carrying.has(player), "it should be on its way");
            context.assertTrue(player.getMainHandStack().isOf(Items.APPLE), "the hand should hold again what it held before");
            List<CinderEntity> thrown = context.getEntitiesAround(ModEntities.CINDER, new BlockPos(1, 3, 1), 3.0);
            context.assertEquals(thrown.size(), 1, "balls in the air");
            context.assertTrue(thrown.getFirst().getVelocity().length() > 1.6, "a throw that was fully wound up should be a hard one");
            thrown.forEach(Entity::discard);
            TestPlayers.leave(player);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aDroppedCinderStaysABall(TestContext context) {
        Vec3d pos = context.getAbsolute(new Vec3d(4.0, 3.0, 4.0));
        ItemEntity item = new ItemEntity(context.getWorld(), pos.x, pos.y, pos.z, new ItemStack(ModItems.CINDER));
        context.getWorld().spawnEntity(item);
        context.runAtTick(4, () -> {
            context.assertTrue(item.isRemoved(), "there should be no item");
            List<CinderEntity> balls = context.getEntitiesAround(ModEntities.CINDER, new BlockPos(4, 3, 4), 4.0);
            context.assertEquals(balls.size(), 1, "balls");
            balls.forEach(Entity::discard);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lodecallBringsTheCinder(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.ASHWOOD);
        CinderEntity.release(context.getWorld(), context.getAbsolute(new Vec3d(1.5, 2.4, 5.5)), Vec3d.ZERO, new ItemStack(ModItems.CINDER), null);
        context.runAtTick(6, () -> SpellRange.castAt(context, player, SpellCatalog.LODECALL, new Vec3d(1.5, 2.3, 5.5)));
        context.runAtTick(36, () -> {
            context.assertTrue(Carrying.has(player), "the ball should have come");
            context.assertTrue(context.getEntitiesAround(ModEntities.CINDER, new BlockPos(4, 3, 4), 8.0).isEmpty(), "there should be only one of it");
            SpellRange.finish(context, player);
        });
    }

    // Thunderheads and the Straystar.

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void aThunderheadWarnsForASecondBeforeItStrikes(TestContext context) {
        GaleballField field = skyField(context);
        ServerPlayerEntity player = flyerAt(context, field.at(0.0, 20.0, 0.0));
        ThunderheadEntity storm = letGo(context, new ThunderheadEntity(ModEntities.THUNDERHEAD, context.getWorld()), field.at(8.0, 21.0, 0.0));
        storm.rest(70);
        float health = player.getHealth();
        int[] warned = {0};
        context.runAtEveryTick(() -> {
            if (storm.mood() == Mood.RUMBLES) {
                warned[0]++;
            }
            if (player.getHealth() < health) {
                context.assertTrue(warned[0] >= ThunderheadEntity.RUMBLE_TICKS, "it only warned for " + warned[0] + " ticks");
                context.assertEquals(storm.mood(), Mood.RESTS, "what it does after it struck");
                finish(context, field, player);
            }
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void aPaddleSendsAThunderheadAtTheNextRival(TestContext context) {
        GaleballField field = skyField(context);
        ServerPlayerEntity batter = flyerAt(context, field.at(0.0, 20.0, 0.0));
        ServerPlayerEntity rival = flyerAt(context, field.at(14.0, 21.0, 5.0));
        ThunderheadEntity storm = letGo(context, new ThunderheadEntity(ModEntities.THUNDERHEAD, context.getWorld()), field.at(3.0, 21.0, 0.0));
        storm.rest(400);
        float health = rival.getHealth();
        context.runAtTick(64, () -> {
            // It has drifted off a little since.
            storm.setPosition(field.at(3.0, 21.0, 0.0));
            batter.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.STORM_PADDLE));
            batter.lookAt(EntityAnchor.EYES, storm.middle());
            StormPaddleItem.swing(batter);
            context.assertEquals(storm.mood(), Mood.BATTED, "its mood");
            context.assertTrue(storm.isBattedBy(batter), "it should know who hit it");
        });
        context.runAtEveryTick(() -> {
            if (rival.getHealth() < health) {
                context.assertEquals(batter.getHealth(), batter.getMaxHealth(), "the health of whoever hit it");
                finish(context, field, batter, rival);
            }
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 300)
    public void theStraystarDartsAwayFromAStraightCharge(TestContext context) {
        GaleballField field = skyField(context);
        ServerWorld world = context.getWorld();
        StraystarEntity star = letGo(context, new StraystarEntity(ModEntities.STRAYSTAR, world), field.at(0.0, 20.0, 0.0));
        BroomEntity broom = broomAt(world, field.at(-8.0, 20.0, 0.0));
        HuskEntity rider = new HuskEntity(EntityType.HUSK, world);
        rider.setAiDisabled(true);
        rider.setPosition(broom.getPos());
        world.spawnEntity(rider);
        rider.startRiding(broom, true);
        context.runAtEveryTick(() -> {
            if (star.getVelocity().length() > 1.35) {
                finish(context, field);
                return;
            }
            Vec3d behind = star.getVelocity().normalize().multiply(-7.0);
            broom.setPosition(star.middle().add(behind).add(0.0, -1.2, 0.0));
            broom.updatePassengerPosition(rider);
            broom.setVelocity(star.middle().subtract(rider.getBoundingBox().getCenter()).normalize().multiply(0.9));
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void aStrayStarGoesIntoTheBagOfWhoeverReachesIt(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        StraystarEntity star = new StraystarEntity(ModEntities.STRAYSTAR, context.getWorld());
        star.setPosition(player.getEyePos().add(0.0, 0.0, 4.0));
        context.assertFalse(star.catchBy(player), "it is too far away");
        star.setPosition(player.getEyePos().add(0.0, 0.0, 2.2));
        context.assertTrue(star.catchBy(player), "it is close enough");
        context.assertEquals(player.getInventory().count(ModItems.STRAYSTAR), 1, "stars in the bag");
        TestPlayers.leave(player);
        context.complete();
    }

    // Matches.

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void aSoloMatchIsFourAgainstFourAndLeavesNothingBehind(TestContext context) {
        ServerWorld world = context.getWorld();
        GaleballField field = skyField(context);
        ServerPlayerEntity player = memberOf(context, House.COMET);
        GaleballMatch match = Matches.startSolo(player, field, Optional.of(House.BRIAR));
        context.runAtTick(30, () -> {
            context.assertEquals(match.phase(), MatchPhase.COUNTDOWN, "the phase");
            context.assertEquals(match.home().house(), House.COMET, "the player's House");
            context.assertEquals(match.away().house(), House.BRIAR, "the rivals' House");
            for (Team team : List.of(match.home(), match.away())) {
                for (Position position : Position.values()) {
                    context.assertEquals(match.all(team, position).size(), position.perTeam(), position + " of " + team.house());
                }
            }
            context.assertTrue(match.everybody().stream().allMatch(body -> body.getVehicle() instanceof BroomEntity), "everybody should be on a broom");
            context.assertEquals(player.getInventory().count(ModItems.STORM_PADDLE), 1, "paddles");
            context.assertEquals(world.getEntitiesByClass(ThunderheadEntity.class, field.surroundings(), storm -> storm.match() == match.id()).size(), 2, "Thunderheads");
            match.close();
        });
        context.runAtTick(33, () -> {
            player.getInventory().updateItems();
            context.assertEquals(player.getInventory().count(ModItems.STORM_PADDLE), 0, "paddles after the match");
            context.assertTrue(Matches.on(world, field).isEmpty(), "the match should be forgotten");
            Entity broom = player.getVehicle();
            List<Entity> left = world.getEntitiesByClass(Entity.class, field.surroundings(), entity -> entity != player && entity != broom);
            context.assertTrue(left.isEmpty(), "left behind: " + left);
            finish(context, field, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void everybodyPlaysForTheirOwnHouse(TestContext context) {
        GaleballField field = skyField(context);
        ServerPlayerEntity one = memberOf(context, House.KILN);
        ServerPlayerEntity two = memberOf(context, House.KILN);
        ServerPlayerEntity rival = memberOf(context, House.TIDE);
        ServerPlayerEntity newcomer = TestPlayers.join(context);
        GaleballMatch match = Matches.startTogether(List.of(one, rival, newcomer, two), field);
        context.runAtTick(10, () -> {
            context.assertEquals(EnumSet.of(match.home().house(), match.away().house()), EnumSet.of(House.KILN, House.TIDE), "the Houses");
            context.assertTrue(match.areMates(one, two), "two of one House should be mates");
            context.assertFalse(match.areMates(one, rival), "two of different Houses should be rivals");
            context.assertTrue(match.areMates(newcomer, rival), "whoever has no House should help the smaller team");
            context.assertEquals(match.everybody().size(), 8, "flyers");
            finish(context, field, one, two, rival, newcomer);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 700)
    public void everyGateCountsWhatItIsWorth(TestContext context) {
        GaleballField field = skyField(context);
        ServerPlayerEntity player = memberOf(context, House.KILN);
        GaleballMatch match = Matches.startSolo(player, field, Optional.of(House.TIDE));
        Deque<Gate> gates = new ArrayDeque<>(field.gates());
        int[] expected = {0, 0};
        context.runAtEveryTick(() -> {
            if (match.phase() != MatchPhase.PLAYING || match.cinder().isEmpty()) {
                return;
            }
            context.assertEquals(match.home().score(), expected[0], "the score of the home team");
            context.assertEquals(match.away().score(), expected[1], "the score of the visitors");
            if (gates.isEmpty()) {
                context.assertEquals(expected[0], 35, "a goal through each gate");
                finish(context, field, player);
                return;
            }
            Gate gate = gates.removeFirst();
            expected[gate.end() == match.home().end() ? 1 : 0] += gate.kind().points();
            shoot(match.cinder().get(), gate);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void aRivalCanSnatchTheCinder(TestContext context) {
        GaleballField field = skyField(context);
        ServerPlayerEntity player = memberOf(context, House.BRIAR);
        GaleballMatch match = Matches.startSolo(player, field, Optional.empty());
        LivingEntity[] victim = new LivingEntity[1];
        context.runAtEveryTick(() -> {
            if (match.phase() != MatchPhase.PLAYING) {
                return;
            }
            if (victim[0] == null) {
                victim[0] = match.all(match.away(), Position.RUNNER).getFirst();
                context.assertTrue(match.cinder().orElseThrow().giveTo(victim[0]), "the Runner should take it");
            } else {
                context.assertTrue(match.carrier().orElse(null) == victim[0], "the match should know who has it");
                context.assertFalse(match.tackle(player, victim[0], 1.0F), "nobody reaches that far");
                BroomEntity broom = (BroomEntity) player.getVehicle();
                broom.setPosition(victim[0].getVehicle().getPos().add(1.0, 0.0, 0.0));
                broom.updatePassengerPosition(player);
                context.assertTrue(match.tackle(player, victim[0], 1.0F), "it should work from here");
                context.assertFalse(Carrying.has(victim[0]), "the Runner should have lost it");
                finish(context, field, player);
            }
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 2400)
    public void catchingTheStraystarBringsTheLastLight(TestContext context) {
        GaleballField field = skyField(context);
        ServerPlayerEntity player = memberOf(context, House.TIDE);
        GaleballMatch match = Matches.startSolo(player, field, Optional.of(House.COMET));
        boolean[] caught = {false};
        int[] expected = {-1};
        context.runAtEveryTick(() -> {
            if (match.phase() == MatchPhase.PLAYING && match.star().isPresent()) {
                StraystarEntity star = match.star().get();
                BroomEntity broom = (BroomEntity) player.getVehicle();
                broom.setPosition(star.middle().add(0.0, -2.0, 0.0));
                broom.updatePassengerPosition(player);
                int before = match.home().score();
                context.assertTrue(star.catchBy(player), "it should be within reach");
                context.assertTrue(star.isRemoved() && match.star().isEmpty(), "it should be gone");
                context.assertEquals(match.home().score(), before + GaleballMatch.STAR_POINTS, "the score");
                context.assertEquals(match.phase(), MatchPhase.LAST_LIGHT, "the phase");
                context.assertEquals(match.ticksLeft(), GaleballMatch.LAST_LIGHT_TICKS, "ticks left");
                caught[0] = true;
            } else if (caught[0] && expected[0] >= 0) {
                if (match.home().score() != expected[0]) {
                    throw new GameTestException("a goal through the crown gate should count double, but the score is " + match.home().score() + " instead of " + expected[0]);
                }
                finish(context, field, player);
            } else if (caught[0] && match.cinder().isPresent()) {
                Gate crown = field.gates(match.away().end()).getLast();
                expected[0] = match.home().score() + 2 * GateKind.CROWN.points();
                shoot(match.cinder().get(), crown);
            }
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 8000)
    public void computerPlayersPlayAWholeMatch(TestContext context) {
        GaleballField field = skyField(context);
        ServerPlayerEntity player = memberOf(context, House.KILN);
        GaleballMatch match = Matches.startSolo(player, field, Optional.of(House.TIDE));
        HousePointsState points = HousePointsState.get(context.getWorld().getServer());
        int before = points.total(House.KILN) + points.total(House.TIDE);
        Set<MatchPhase> seen = EnumSet.noneOf(MatchPhase.class);
        List<LivingEntity> outside = new ArrayList<>();
        context.runAtEveryTick(() -> {
            seen.add(match.phase());
            match.everybody().stream().filter(body -> body instanceof FlyerEntity && field.outwards(body.getPos()) > 1.35).forEach(outside::add);
            if (!match.isOver()) {
                return;
            }
            context.assertTrue(seen.containsAll(EnumSet.of(MatchPhase.COUNTDOWN, MatchPhase.PLAYING, MatchPhase.LAST_LIGHT, MatchPhase.FINISHED)), "it only went through " + seen);
            context.assertTrue(match.home().score() + match.away().score() >= GaleballMatch.STAR_POINTS, "somebody should have scored");
            // A Thunderhead can knock somebody out for a moment, until the wind has them back.
            context.assertTrue(outside.size() < 60, "they should stay on the field, but some were outside for " + outside.size() + " ticks");
            if (match.winner().isPresent()) {
                context.assertTrue(points.total(House.KILN) + points.total(House.TIDE) >= before + 50, "the winners' House should get points");
            }
            finish(context, field, player);
        });
    }

    // The field itself.

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1000)
    public void aFieldRisesAndItsBellCallsToAMatch(TestContext context) {
        ServerWorld world = context.getWorld();
        ServerPlayerEntity player = memberOf(context, House.TIDE);
        BlockPos from = new BlockPos(5000, 0, 9000);
        load(world, from.north(42), true);
        boolean[] stands = {false};
        GaleballField field = GaleballFields.raise(world, from, Direction.NORTH, () -> stands[0] = true);
        boolean[] rung = {false};
        context.runAtEveryTick(() -> {
            if (!stands[0]) {
                return;
            }
            if (rung[0]) {
                context.assertTrue(Matches.on(world, field).isEmpty(), "the match should have been stopped");
                finish(context, field, player);
                return;
            }
            lookOver(context, field);
            player.teleport(world, field.at(0.0, 1.0, 30.0).x, field.at(0.0, 1.0, 30.0).y, field.at(0.0, 1.0, 30.0).z, 0.0F, 0.0F);
            BlockPos bell = bellsOf(world, field).getFirst();
            world.getBlockState(bell).onUse(world, player, new BlockHitResult(Vec3d.ofCenter(bell), Direction.NORTH, bell, false));
            Optional<GaleballMatch> match = Matches.on(world, field);
            context.assertTrue(match.filter(game -> game.has(player)).isPresent(), "the bell should start a match");
            context.assertEquals(run(player, "wiz galeball start solo"), 0, "a second match on the same field");
            context.assertEquals(run(player, "wiz galeball stop"), 1, "stopping it");
            context.assertTrue(match.get().isOver(), "it should be over");
            rung[0] = true;
        });
    }

    /** Everything stands where the rules expect it, and joins up as if somebody had built it by hand. */
    private static void lookOver(TestContext context, GaleballField field) {
        ServerWorld world = context.getWorld();
        context.assertEquals(GaleballFields.get(world).nearest(field.at(0.0, 0.0, 0.0), 20.0), Optional.of(field), "the field in the list");
        for (Gate gate : field.gates()) {
            BlockPos foot = field.block(gate.end() * GaleballField.MAST, Gate.footOf(gate.kind()), 0);
            context.assertTrue(world.getBlockState(foot).isOf(ModBlocks.GATES.get(gate.kind())), "there is no " + gate.kind() + " at " + foot);
        }
        context.assertEquals(bellsOf(world, field).size(), 2, "bells");
        List<String> odd = new ArrayList<>();
        for (BlockPos pos : blocksOf(field)) {
            BlockState state = world.getBlockState(pos);
            if (!state.isAir() && Block.postProcessState(state, world, pos) != state) {
                odd.add(state + " at " + field.locate(Vec3d.ofBottomCenter(pos)));
            }
        }
        context.assertTrue(odd.isEmpty(), odd.size() + " blocks do not fit their neighbours, such as " + odd.stream().findFirst().orElse(""));
    }

    private static List<BlockPos> bellsOf(ServerWorld world, GaleballField field) {
        List<BlockPos> bells = new ArrayList<>();
        for (BlockPos pos : blocksOf(field)) {
            if (world.getBlockState(pos).isOf(ModBlocks.SHIP_BELL) && field.isBell(pos)) {
                bells.add(pos.toImmutable());
            }
        }
        return bells;
    }

    private static Iterable<BlockPos> blocksOf(GaleballField field) {
        Box around = field.surroundings();
        return BlockPos.iterate(BlockPos.ofFloored(around.minX, field.center().getY() - 1, around.minZ), BlockPos.ofFloored(around.maxX, field.center().getY() + 40, around.maxZ));
    }

    private static int run(ServerPlayerEntity player, String command) {
        try {
            return player.server.getCommandManager().getDispatcher().execute(command, player.getCommandSource().withLevel(2));
        } catch (CommandSyntaxException e) {
            throw new GameTestException(command + ": " + e.getMessage());
        }
    }
}
