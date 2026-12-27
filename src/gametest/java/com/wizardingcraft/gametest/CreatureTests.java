package com.wizardingcraft.gametest;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.entity.creature.GalehornEntity;
import com.wizardingcraft.entity.creature.NetcasterEntity;
import com.wizardingcraft.entity.creature.PostPuffinEntity;
import com.wizardingcraft.entity.creature.SaltwyrmEntity;
import com.wizardingcraft.entity.creature.SaltwyrmEntity.Mood;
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
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The creatures of the Skerry. Those that hunt players have a batch each, so that they leave other tests alone. */
public class CreatureTests implements FabricGameTest {
    private static final double EYES = SaltwyrmEntity.TALLEST + 0.75;

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600, batchId = "snuffer_lamps")
    public void theSnufferPutsOutLamps(TestContext context) {
        BlockPos torch = new BlockPos(6, 2, 6);
        BlockPos lantern = new BlockPos(1, 2, 6);
        for (BlockPos lamp : List.of(torch, lantern)) {
            context.setBlockState(lamp.down(), Blocks.STONE);
        }
        context.setBlockState(torch, Blocks.TORCH);
        context.setBlockState(lantern, Blocks.LANTERN);
        context.spawnMob(ModEntities.SNUFFER, new BlockPos(3, 2, 1));
        context.addInstantFinalTask(() -> {
            context.assertEquals(context.getBlockState(torch).getLuminance(), 0, "light of the torch");
            context.assertEquals(context.getBlockState(lantern).getLuminance(), 0, "light of the lantern");
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400, batchId = "snuffer_chill")
    public void theSnufferDrinksWarmthAndFearsLamplight(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        SnufferEntity snuffer = context.spawnMob(ModEntities.SNUFFER, new BlockPos(4, 2, 5));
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
        context.runAtTick(161, () -> context.addInstantFinalTask(() -> {
            context.assertTrue(snuffer.isDead() || snuffer.getHealth() < 10.0F, "lamplight should burn it: " + snuffer.getHealth());
            TestPlayers.leave(player);
        }));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400, batchId = "netcaster")
    public void theNetcasterThrowsItsNet(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        NetcasterEntity crab = context.spawnMob(ModEntities.NETCASTER, new BlockPos(5, 2, 5));
        context.addInstantFinalTask(() -> {
            context.assertTrue(player.hasStatusEffect(ModStatusEffects.NETTED), "the player should be in the net");
            context.assertTrue(crab.isAlive(), "the crab should be alive");
            TestPlayers.leave(player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 900, batchId = "wrecker")
    public void theWreckerCastsAndClashes(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.LODESTAR);
        WreckerEntity wrecker = context.spawnMob(ModEntities.WRECKER, new BlockPos(5, 2, 5));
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
        GalehornEntity galehorn = context.spawnMob(ModEntities.GALEHORN, new BlockPos(3, 2, 3));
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
        PostPuffinEntity puffin = context.spawnMob(ModEntities.POST_PUFFIN, new BlockPos(2, 2, 2));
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

    /** On open ground next to the range, with room for all of it. */
    private static SaltwyrmEntity summonWyrm(TestContext context) {
        return context.spawnMob(ModEntities.SALTWYRM, new BlockPos(14, 2, 3));
    }

    private static List<SaltwyrmSegmentEntity> bodyOf(ServerWorld world, SaltwyrmEntity wyrm) {
        return world.getEntitiesByClass(SaltwyrmSegmentEntity.class, wyrm.getBoundingBox().expand(40.0), segment -> segment.head() == wyrm);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, skyAccess = true, tickLimit = 300, batchId = "saltwyrm_body")
    public void theSaltwyrmHasABodyThatCanBeHit(TestContext context) {
        SaltwyrmEntity wyrm = summonWyrm(context);
        context.runAtTick(60, () -> {
            List<SaltwyrmSegmentEntity> body = bodyOf(context.getWorld(), wyrm);
            context.assertEquals(body.size(), SaltwyrmEntity.PIECES, "pieces of its body");
            for (SaltwyrmSegmentEntity segment : body) {
                context.assertTrue(segment.distanceTo(wyrm) < SaltwyrmEntity.PIECES * SaltwyrmEntity.APART + 2.0, "a piece was left behind");
            }
            float before = wyrm.getHealth();
            context.assertTrue(body.get(5).damage(context.getWorld().getDamageSources().magic(), 20.0F), "its body should feel a blow");
            context.assertTrue(wyrm.getHealth() < before, "a blow on its body should hurt it");
            wyrm.kill();
        });
        context.runAtTick(61, () -> context.addInstantFinalTask(() -> {
            context.assertTrue(wyrm.isRemoved(), "it should have crumbled");
            context.assertTrue(bodyOf(context.getWorld(), wyrm).isEmpty(), "nothing of its body should be left");
            List<ItemEntity> left = context.getWorld().getEntitiesByClass(ItemEntity.class, wyrm.getBoundingBox().expand(12.0), item -> item.getStack().isOf(ModItems.SALTWYRM_FANG));
            context.assertFalse(left.isEmpty(), "it should have left a fang behind");
        }));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, skyAccess = true, tickLimit = 400, batchId = "saltwyrm_stare")
    public void whoeverMeetsItsEyeTurnsToSalt(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        SaltwyrmEntity wyrm = summonWyrm(context);
        context.runAtTick(20, () -> {
            wyrm.setTarget(player);
            wyrm.turn(Mood.WARNS);
        });
        context.runAtEveryTick(() -> player.lookAt(EntityAnchor.EYES, wyrm.getPos().add(0.0, EYES, 0.0)));
        context.addInstantFinalTask(() -> {
            context.assertTrue(player.hasStatusEffect(ModStatusEffects.SALTED), "the player should be crusted in salt");
            wyrm.discard();
            TestPlayers.leave(player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, skyAccess = true, tickLimit = 400, batchId = "saltwyrm_mirror")
    public void aMirrorTurnsItsStareAgainstIt(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.LODESTAR);
        SaltwyrmEntity wyrm = summonWyrm(context);
        context.runAtTick(20, () -> {
            wyrm.setTarget(player);
            wyrm.turn(Mood.WARNS);
        });
        context.runAtEveryTick(() -> {
            if (wyrm.mood() == Mood.STARES && wyrm.moodTicks() == 2) {
                SpellRange.castAt(context, player, SpellCatalog.MIRRORWARD, context.getRelative(wyrm.getPos().add(0.0, EYES, 0.0)));
            }
        });
        context.addInstantFinalTask(() -> {
            context.assertTrue(wyrm.mood() == Mood.DAZED, "it should be dazed, but it " + wyrm.mood());
            context.assertFalse(player.hasStatusEffect(ModStatusEffects.SALTED), "the player should be safe behind the mirror");
            context.assertTrue(wyrm.getHealth() < wyrm.getMaxHealth(), "it should have hurt itself");
            wyrm.discard();
            TestPlayers.leave(player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, skyAccess = true, tickLimit = 600, batchId = "saltwyrm_burrow")
    public void itSwimsThroughTheGroundAndComesUpAgain(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        SaltwyrmEntity wyrm = summonWyrm(context);
        Set<Mood> seen = EnumSet.noneOf(Mood.class);
        double[] lowest = {Double.MAX_VALUE};
        context.runAtTick(20, () -> {
            wyrm.setTarget(player);
            wyrm.turn(Mood.BURROWS);
        });
        double ground = context.getAbsolute(new Vec3d(0.0, 1.0, 0.0)).y;
        context.runAtEveryTick(() -> {
            player.setHealth(20.0F);
            seen.add(wyrm.mood());
            lowest[0] = Math.min(lowest[0], wyrm.getY());
        });
        context.addInstantFinalTask(() -> {
            context.assertTrue(seen.contains(Mood.LEAPS), "it should have come out of the ground");
            context.assertTrue(lowest[0] < ground - 2.0, "it should have been under the ground: " + lowest[0]);
            context.assertTrue(wyrm.mood() == Mood.CIRCLES && wyrm.isOnGround() && wyrm.getY() > ground - 1.5, "it should be back on the ground: " + wyrm.getY() + " " + wyrm.mood());
            wyrm.discard();
            TestPlayers.leave(player);
        });
    }
}
