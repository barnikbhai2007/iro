package com.wizardingcraft.gametest;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.entity.creature.GalehornEntity;
import com.wizardingcraft.entity.creature.NetcasterEntity;
import com.wizardingcraft.entity.creature.PostPuffinEntity;
import com.wizardingcraft.entity.creature.SaltwyrmEntity.Mood;
import com.wizardingcraft.entity.creature.SaltwyrmEntity;
import com.wizardingcraft.entity.creature.SaltwyrmSegmentEntity;
import com.wizardingcraft.entity.creature.SnufferEntity;
import com.wizardingcraft.entity.creature.WreckerEntity;
import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.post.PostAddress;
import com.wizardingcraft.post.PostFlight;
import com.wizardingcraft.post.PostOffice;
import com.wizardingcraft.post.PuffinPost;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.SpellCastService;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.clash.SpellClashes;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryOps;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** The creatures of the Skerry. Those that hunt players have a batch each, so that they leave other tests alone. */
public class CreatureTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600, batchId = "snuffer_lamps")
    public void theSnufferPutsOutLamps(TestContext context) {
        BlockPos torch = new BlockPos(6, 2, 6);
        BlockPos lantern = new BlockPos(1, 2, 6);
        for (BlockPos lamp : List.of(torch, lantern)) {
            context.setBlockState(lamp.down(), Blocks.STONE);
        }
        context.setBlockState(torch, Blocks.TORCH);
        context.setBlockState(lantern, Blocks.LANTERN);
        context.spawnEntity(ModEntities.SNUFFER, new BlockPos(3, 2, 1));
        context.addInstantFinalTask(() -> {
            context.assertEquals(context.getBlockState(torch).getLuminance(), 0, "light of the torch");
            context.assertEquals(context.getBlockState(lantern).getLuminance(), 0, "light of the lantern");
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400, batchId = "snuffer_chill")
    public void theSnufferDrinksWarmthAndFearsLamplight(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        SnufferEntity snuffer = context.spawnEntity(ModEntities.SNUFFER, new BlockPos(4, 2, 5));
        snuffer.setHealth(20.0F);
        context.runAtTick(160, () -> {
            context.assertTrue(player.hasStatusEffect(StatusEffects.DARKNESS), "it should be dark around the player");
            context.assertTrue(player.getHealth() < 20.0F, "the player should have lost warmth: " + player.getHealth());
            context.assertTrue(player.getFrozenTicks() > 0, "the player should be cold");
            context.assertTrue(snuffer.getHealth() > 20.0F, "the snuffer should have fed: " + snuffer.getHealth());
            ArrowEntity arrow = new ArrowEntity(context.getWorld(), player, new ItemStack(Items.ARROW), null);
            context.assertFalse(snuffer.damage(context.getWorld().getDamageSources().arrow(arrow, player), 9.0F), "arrows should ring off the bell");
            player.setHealth(20.0F);
            SpellRange.castAt(context, player, SpellCatalog.LANTERN_WHALE, SpellRange.chestOf(context, snuffer));
        });
        context.runAtTick(162 + SpellCatalog.LANTERN_WHALE.maxChargeTicks(), () -> {
            player.lookAt(EntityAnchor.EYES, snuffer.getEyePos());
            SpellCastService.handleRelease(player, player.getRotationVector());
            context.addInstantFinalTask(() -> {
                context.assertTrue(snuffer.isDead() || snuffer.getHealth() < 10.0F, "lamplight should burn it: " + snuffer.getHealth());
                TestPlayers.leave(player);
            });
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400, batchId = "netcaster")
    public void theNetcasterThrowsItsNet(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        NetcasterEntity crab = context.spawnEntity(ModEntities.NETCASTER, new BlockPos(5, 2, 5));
        Vec3d away = crab.getPos();
        context.runAtEveryTick(() -> {
            // Should its first net get caught on something, it comes to bite. It is to try another net instead.
            player.setHealth(20.0F);
            player.setVelocity(Vec3d.ZERO);
            if (crab.distanceTo(player) < 3.5F) {
                crab.refreshPositionAndAngles(away.x, away.y, away.z, crab.getYaw(), 0.0F);
            }
        });
        context.addInstantFinalTask(() -> {
            context.assertTrue(player.hasStatusEffect(ModStatusEffects.NETTED), "the player should be in the net");
            context.assertTrue(crab.isAlive(), "the crab should be alive");
            TestPlayers.leave(player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 900, batchId = "wrecker")
    public void theWreckerCastsAndClashes(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.LODESTAR);
        WreckerEntity wrecker = context.spawnEntity(ModEntities.WRECKER, new BlockPos(5, 2, 5));
        boolean[] hasCast = new boolean[1];
        context.runAtEveryTick(() -> {
            player.setHealth(20.0F);
            wrecker.setHealth(wrecker.getMaxHealth());
            hasCast[0] |= !context.getWorld().getEntitiesByClass(SpellBoltEntity.class, wrecker.getBoundingBox().expand(16.0), bolt -> bolt.getOwner() == wrecker).isEmpty();
            if (context.getTick() > 60 && context.getTick() % 24 == 0 && !SpellClashes.isClashing(player)) {
                WizardDataManager.update(player, data -> data.withMana(100.0F));
                SpellRange.castAt(context, player, SpellCatalog.BELLSTRIKE, SpellRange.chestOf(context, wrecker));
            }
        });
        boolean[] hasClashed = new boolean[1];
        context.addInstantFinalTask(() -> {
            hasClashed[0] |= SpellClashes.isClashing(player);
            context.assertTrue(hasCast[0], "the wrecker should have cast something");
            context.assertTrue(hasClashed[0], "its spell should have met the player's");
            wrecker.discard();
            TestPlayers.leave(player);
        });
    }

    private static GalehornEntity offerHeather(TestContext context, ServerPlayerEntity player) {
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModBlocks.HEATHER, 2));
        GalehornEntity galehorn = context.spawnEntity(ModEntities.GALEHORN, new BlockPos(3, 2, 3));
        context.runAtTick(5, () -> {
            player.interact(galehorn, Hand.MAIN_HAND);
            context.assertTrue(galehorn.isCourting(), "it should have accepted the heather");
        });
        return galehorn;
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 300)
    public void theGalehornTrustsWhoeverStandsStill(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        GalehornEntity galehorn = offerHeather(context, player);
        context.runAtTick(40, () -> context.assertFalse(galehorn.isTamed(), "it should take its time"));
        context.runAtTick(5 + GalehornEntity.COURTSHIP_TICKS + 40, () -> {
            context.assertTrue(galehorn.isOwner(player), "it should trust the player now");
            player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            player.interact(galehorn, Hand.MAIN_HAND);
            context.assertTrue(player.getVehicle() == galehorn, "the player should be in the saddle");
            context.assertTrue(galehorn.getControllingPassenger() == player, "the player should hold the reins");
            player.stopRiding();
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void theGalehornShiesAwayFromWhoeverMoves(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        GalehornEntity galehorn = offerHeather(context, player);
        context.runAtTick(30, () -> player.setPosition(player.getPos().add(1.2, 0.0, 0.0)));
        context.runAtTick(120, () -> {
            context.assertFalse(galehorn.isTamed() || galehorn.isCourting(), "it should have shied away");
            SpellRange.finish(context, player);
        });
    }

    private static PostPuffinEntity puffinOf(TestContext context, ServerPlayerEntity player) {
        // On its way up it leaves the few chunks that belong to the test.
        ChunkPos.stream(new ChunkPos(context.getAbsolutePos(BlockPos.ORIGIN)), 2).forEach(chunk -> context.getWorld().setChunkForced(chunk.x, chunk.z, true));
        PostPuffinEntity puffin = context.spawnEntity(ModEntities.POST_PUFFIN, new BlockPos(2, 2, 2));
        puffin.setOwner(player);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.CAKE));
        return puffin;
    }

    private static ServerPlayerEntity recipient(TestContext context) {
        ServerPlayerEntity recipient = TestPlayers.join(context);
        Vec3d place = context.getAbsolute(new Vec3d(5.5, 2.0, 5.5));
        recipient.refreshPositionAndAngles(place.x, place.y, place.z, 0.0F, 0.0F);
        return recipient;
    }

    private static boolean isHome(ServerPlayerEntity player) {
        return !player.getServerWorld().getEntitiesByClass(PostPuffinEntity.class, player.getBoundingBox().expand(10.0), puffin -> puffin.isOwner(player) && !puffin.isBusy()).isEmpty();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, skyAccess = true, tickLimit = 1200)
    public void aPuffinCarriesAParcelAndComesBack(TestContext context) {
        ServerPlayerEntity sender = SpellRange.join(context, WandKind.DRIFTWOOD);
        ServerPlayerEntity recipient = recipient(context);
        PostPuffinEntity puffin = puffinOf(context, sender);
        context.runAtTick(5, () -> {
            PuffinPost.send(sender, puffin.getId(), recipient.getUuid());
            context.assertTrue(sender.getMainHandStack().isEmpty() && puffin.isBusy() && puffin.parcel().isOf(Items.CAKE), "the puffin should have taken the cake");
        });
        context.runAtTick(6, () -> context.addInstantFinalTask(() -> {
            context.assertTrue(recipient.getInventory().contains(new ItemStack(Items.CAKE)), "the cake should have arrived");
            context.assertTrue(isHome(sender), "the puffin should be back");
            TestPlayers.leave(sender);
            TestPlayers.leave(recipient);
        }));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, skyAccess = true, tickLimit = 1200)
    public void parcelsForNobodyComeBack(TestContext context) {
        ServerPlayerEntity sender = SpellRange.join(context, WandKind.DRIFTWOOD);
        ServerPlayerEntity recipient = recipient(context);
        PostPuffinEntity puffin = puffinOf(context, sender);
        context.runAtTick(5, () -> PuffinPost.send(sender, puffin.getId(), recipient.getUuid()));
        context.runAtTick(20, () -> {
            context.assertTrue(sender.getMainHandStack().isEmpty(), "the puffin should have taken the cake");
            TestPlayers.leave(recipient);
            context.addInstantFinalTask(() -> {
                context.assertTrue(sender.getInventory().contains(new ItemStack(Items.CAKE)), "the cake should have come back");
                context.assertTrue(isHome(sender), "the puffin should be back");
                TestPlayers.leave(sender);
            });
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void strangersCannotUseSomebodysPuffin(TestContext context) {
        ServerPlayerEntity owner = SpellRange.join(context, WandKind.DRIFTWOOD);
        ServerPlayerEntity stranger = recipient(context);
        PostPuffinEntity puffin = puffinOf(context, owner);
        stranger.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.DIAMOND));
        PuffinPost.send(stranger, puffin.getId(), owner.getUuid());
        context.assertFalse(puffin.isBusy(), "the puffin should only listen to its owner");
        context.assertTrue(stranger.getMainHandStack().isOf(Items.DIAMOND), "the diamond should still be there");
        SpellRange.finish(context, owner, stranger);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void flightsSurviveARestart(TestContext context) {
        NbtCompound puffin = new NbtCompound();
        puffin.putString("id", "wizardingcraft:post_puffin");
        PostAddress sender = new PostAddress(true, UUID.randomUUID(), "Sender");
        PostFlight flight = new PostFlight(puffin, new ItemStack(Items.CAKE), sender, new PostAddress(false, UUID.randomUUID(), "well.lamp_hall"), 1234L);
        PostOffice office = new PostOffice();
        office.add(flight);
        RegistryOps<NbtElement> ops = RegistryOps.of(NbtOps.INSTANCE, context.getWorld().getRegistryManager());
        NbtElement saved = office.writeNbt(new NbtCompound(), context.getWorld().getRegistryManager()).getList("flights", NbtElement.COMPOUND_TYPE).getFirst();
        PostFlight again = PostFlight.CODEC.parse(ops, saved).getOrThrow();
        context.assertEquals(again.to(), flight.to(), "destination after a restart");
        context.assertEquals(again.sender(), flight.sender(), "sender after a restart");
        context.assertEquals(again.puffin(), flight.puffin(), "puffin after a restart");
        context.assertTrue(ItemStack.areEqual(again.parcel(), flight.parcel()) && again.landsAt() == 1234L, "parcel after a restart: " + again);
        context.complete();
    }

    /**
     * Open ground far away from everything else, with room for all of a Saltwyrm, which arrives as soon as the ground is
     * there. The test runner wants to know from the start what is to happen, so all of it waits for the wyrm.
     */
    private static final class Arena {
        private static final AtomicInteger NUMBER = new AtomicInteger();
        private static final int CHUNKS = 3;
        private static final int LOADING_TICKS = 40;

        private final TestContext context;
        private final Vec3d middle;
        private final ServerPlayerEntity player;
        private SaltwyrmEntity wyrm;

        /** @param mood what it does first, or null to leave that to it */
        Arena(TestContext context, WandKind wand, double away, Mood mood) {
            this.context = context;
            middle = new Vec3d(9000.5 + 400.0 * NUMBER.getAndIncrement(), context.getAbsolute(new Vec3d(0.0, 1.0, 0.0)).y, -9000.5);
            load(true);
            player = SpellRange.equip(TestPlayers.join(context), wand);
            player.refreshPositionAndAngles(middle.x, middle.y, middle.z, 0.0F, 0.0F);
            context.runAtTick(LOADING_TICKS, () -> {
                SaltwyrmEntity summoned = new SaltwyrmEntity(ModEntities.SALTWYRM, context.getWorld());
                summoned.refreshPositionAndAngles(middle.x + away, middle.y, middle.z, 90.0F, 0.0F);
                context.getWorld().spawnEntity(summoned);
                if (mood != null) {
                    summoned.setTarget(player);
                    summoned.turn(mood);
                }
                wyrm = summoned;
            });
        }

        private void load(boolean loaded) {
            ChunkPos here = new ChunkPos(BlockPos.ofFloored(middle));
            ChunkPos.stream(here, CHUNKS).forEach(chunk -> context.getWorld().setChunkForced(chunk.x, chunk.z, loaded));
        }

        void eachTick(Runnable action) {
            context.runAtEveryTick(() -> {
                if (wyrm != null) {
                    player.setHealth(20.0F);
                    action.run();
                }
            });
        }

        void until(Runnable check) {
            context.addInstantFinalTask(() -> {
                context.assertTrue(wyrm != null, "it should be there by now");
                check.run();
                wyrm.discard();
                TestPlayers.leave(player);
                load(false);
            });
        }

        List<SaltwyrmSegmentEntity> body() {
            return context.getWorld().getEntitiesByClass(SaltwyrmSegmentEntity.class, wyrm.getBoundingBox().expand(40.0), segment -> segment.head() == wyrm);
        }

        Vec3d eyes() {
            return wyrm.getPos().add(0.0, SaltwyrmEntity.TALLEST + 0.75, 0.0);
        }
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 500)
    public void theSaltwyrmHasABodyThatCanBeHit(TestContext context) {
        Arena arena = new Arena(context, WandKind.DRIFTWOOD, 16.0, null);
        arena.player.changeGameMode(GameMode.CREATIVE);
        context.runAtTick(Arena.LOADING_TICKS + 60, () -> {
            List<SaltwyrmSegmentEntity> body = arena.body();
            context.assertEquals(body.size(), SaltwyrmEntity.PIECES, "pieces of its body");
            for (SaltwyrmSegmentEntity segment : body) {
                context.assertTrue(segment.distanceTo(arena.wyrm) < SaltwyrmEntity.PIECES * SaltwyrmEntity.APART + 2.0, "a piece was left behind");
            }
            float before = arena.wyrm.getHealth();
            context.assertTrue(body.get(5).damage(context.getWorld().getDamageSources().magic(), 20.0F), "its body should feel a blow");
            context.assertTrue(arena.wyrm.getHealth() < before, "a blow on its body should hurt it");
            arena.wyrm.kill();
        });
        arena.until(() -> {
            context.assertTrue(arena.wyrm.isRemoved(), "it should have crumbled");
            context.assertTrue(arena.body().isEmpty(), "nothing of its body should be left");
            List<ItemEntity> left = context.getWorld().getEntitiesByClass(ItemEntity.class, arena.wyrm.getBoundingBox().expand(12.0), item -> item.getStack().isOf(ModItems.SALTWYRM_FANG));
            context.assertFalse(left.isEmpty(), "it should have left a fang behind");
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 500)
    public void whoeverMeetsItsEyeTurnsToSalt(TestContext context) {
        Arena arena = new Arena(context, WandKind.DRIFTWOOD, 11.0, Mood.WARNS);
        arena.eachTick(() -> arena.player.lookAt(EntityAnchor.EYES, arena.eyes()));
        arena.until(() -> context.assertTrue(arena.player.hasStatusEffect(ModStatusEffects.SALTED), "the player should be crusted in salt"));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 500)
    public void whoeverLooksAwayIsSafe(TestContext context) {
        Arena arena = new Arena(context, WandKind.DRIFTWOOD, 11.0, Mood.WARNS);
        Set<Mood> seen = EnumSet.noneOf(Mood.class);
        arena.eachTick(() -> {
            seen.add(arena.wyrm.mood());
            arena.player.lookAt(EntityAnchor.EYES, arena.player.getEyePos().multiply(2.0).subtract(arena.eyes()));
            context.assertFalse(arena.player.hasStatusEffect(ModStatusEffects.SALTED), "somebody who looks away should be safe");
        });
        arena.until(() -> context.assertTrue(seen.contains(Mood.STARES) && arena.wyrm.mood() == Mood.CIRCLES, "it should have given up"));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 500)
    public void aMirrorTurnsItsStareAgainstIt(TestContext context) {
        Arena arena = new Arena(context, WandKind.LODESTAR, 11.0, Mood.WARNS);
        boolean[] isUp = new boolean[1];
        arena.eachTick(() -> {
            if (arena.wyrm.mood() == Mood.STARES && !isUp[0]) {
                isUp[0] = true;
                SpellRange.castAt(context, arena.player, SpellCatalog.MIRRORWARD, context.getRelative(arena.eyes()));
            }
        });
        arena.until(() -> {
            context.assertTrue(arena.wyrm.mood() == Mood.DAZED, "it should be dazed, but it " + arena.wyrm.mood());
            context.assertFalse(arena.player.hasStatusEffect(ModStatusEffects.SALTED), "the player should be safe behind the mirror");
            context.assertTrue(arena.wyrm.getHealth() < arena.wyrm.getMaxHealth(), "it should have hurt itself");
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 700)
    public void itSwimsThroughTheGroundAndComesUpAgain(TestContext context) {
        Arena arena = new Arena(context, WandKind.DRIFTWOOD, 14.0, Mood.BURROWS);
        Set<Mood> seen = EnumSet.noneOf(Mood.class);
        double[] lowest = {Double.MAX_VALUE};
        double ground = arena.middle.y;
        arena.eachTick(() -> {
            seen.add(arena.wyrm.mood());
            lowest[0] = Math.min(lowest[0], arena.wyrm.getY());
        });
        arena.until(() -> {
            context.assertTrue(seen.contains(Mood.LEAPS), "it should have come out of the ground");
            context.assertTrue(lowest[0] < ground - 2.0, "it should have been under the ground: " + lowest[0]);
            context.assertTrue(arena.wyrm.mood() == Mood.CIRCLES && arena.wyrm.isOnGround() && arena.wyrm.getY() > ground - 1.5,
                    "it should be back on the ground: " + arena.wyrm.getY() + " " + arena.wyrm.mood());
        });
    }

    /** It fights a player who only stands there, until it has shown everything. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 2400)
    public void inALongFightItShowsAllItCanDo(TestContext context) {
        Arena arena = new Arena(context, WandKind.DRIFTWOOD, 12.0, null);
        Set<Mood> seen = EnumSet.noneOf(Mood.class);
        arena.eachTick(() -> {
            seen.add(arena.wyrm.mood());
            context.assertTrue(arena.wyrm.distanceTo(arena.player) < 40.0F && arena.wyrm.getY() > arena.middle.y - 8.0, "it got lost at " + arena.wyrm.getPos());
        });
        arena.until(() -> context.assertTrue(seen.containsAll(EnumSet.complementOf(EnumSet.of(Mood.DAZED))), "so far it only " + seen));
    }
}
