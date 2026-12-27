package com.wizardingcraft.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.entity.creature.SaltwyrmEntity;
import com.wizardingcraft.entity.creature.SnufferEntity;
import com.wizardingcraft.entity.creature.WreckerEntity;
import com.wizardingcraft.house.House;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.showcase.CinematicSky;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.travel.SkerryWell;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.GameRules;

import java.util.List;

/** The commands for filming. Boss fights and the sky have a batch each, because they reach far beyond their own test. */
public class ShowcaseTests implements FabricGameTest {
    private static final int DAY = 24_000;

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void theShowcaseKitHasEverything(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        PlayerInventory inventory = player.getInventory();
        inventory.setStack(0, new ItemStack(Items.CAKE));
        inventory.setStack(20, new ItemStack(ModItems.GLIMJAR));
        run(player, "wiz kit showcase");
        List<Item> expected = List.of(ModItems.WANDS.get(WandKind.LODESTAR), ModItems.BROOMS.get(BroomKind.PEREGRINE), ModItems.FOGWEAVE_MANTLE,
                ModItems.SOUNDINGS_CHART, ModItems.EBBGLASS, ModItems.GLIMJAR, ModItems.MOONSALT, ModItems.BREWS.get(Brew.FAIRWIND_CORDIAL));
        for (int slot = 0; slot < expected.size(); slot++) {
            context.assertTrue(inventory.getStack(slot).isOf(expected.get(slot)), "slot " + slot + " holds " + inventory.getStack(slot));
        }
        context.assertTrue(inventory.count(Items.CAKE) == 1, "what was in the hand must not get lost");
        context.assertTrue(inventory.count(ModItems.GLIMJAR) == 1, "nobody needs a second jar");
        context.assertTrue(inventory.selectedSlot == 0, "the wand is in the hand");
        WizardData data = WizardDataManager.get(player);
        context.assertTrue(data.knownSpells().containsAll(SpellCatalog.allIds()), "all spells are known");
        context.assertTrue(data.knownTidewells().size() == SkerryWell.values().length, "all wells of the Skerry are known");

        run(player, "wiz kit showcase");
        context.assertTrue(expected.stream().allMatch(item -> inventory.count(item) == (item == ModItems.MOONSALT ? 16 : 1)), "asking twice gives nothing twice");
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void theSeekerKitWearsTheColoursOfTheHouse(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        WizardDataManager.update(player, data -> data.withHouse(House.TIDE));
        player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        run(player, "wiz kit seeker");
        context.assertTrue(player.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.FLYING_GOGGLES), "goggles on");
        context.assertTrue(player.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItems.JERSEYS.get(House.TIDE)), "in the colours of Tide");
        context.assertTrue(player.getEquippedStack(EquipmentSlot.LEGS).isOf(ModItems.FLYING_BREECHES), "breeches on");
        context.assertTrue(player.getEquippedStack(EquipmentSlot.FEET).isOf(ModItems.FLYING_BOOTS), "boots on");
        context.assertTrue(player.getInventory().count(Items.DIAMOND_HELMET) == 1, "the helmet is still there");
        context.assertTrue(player.getInventory().getStack(0).isOf(ModItems.BROOMS.get(BroomKind.PEREGRINE)), "the broom comes first");
        context.assertTrue(player.getInventory().getStack(1).isOf(ModItems.STORM_PADDLE) && player.getInventory().getStack(2).isOf(ModItems.CINDER), "paddle and ball");
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400, batchId = "encounter_wrecker")
    public void aWreckerStepsOutOfTheFog(TestContext context) {
        encounter(context, "wrecker", WreckerEntity.class, 1);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400, batchId = "encounter_snuffers")
    public void aSwarmOfSnuffersGathers(TestContext context) {
        encounter(context, "snuffers", SnufferEntity.class, 5);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400, batchId = "encounter_saltwyrm")
    public void aSaltwyrmComesThroughTheGround(TestContext context) {
        encounter(context, "saltwyrm", SaltwyrmEntity.class, 1);
    }

    private static void encounter(TestContext context, String name, Class<? extends MobEntity> kind, int count) {
        ServerPlayerEntity player = TestPlayers.join(context);
        ServerWorld world = context.getWorld();
        // Above the walls of the test, with nothing in the way.
        player.refreshPositionAndAngles(player.getX(), player.getY() + 12.0, player.getZ(), 0.0F, 0.0F);
        ChunkPos.stream(player.getChunkPos(), 3).forEach(chunk -> world.setChunkForced(chunk.x, chunk.z, true));
        context.runAtTick(20, () -> run(player, "wiz boss spawn " + name));
        context.runAtEveryTick(() -> player.setHealth(player.getMaxHealth()));
        context.runAtTick(40, () -> context.addInstantFinalTask(() -> {
            List<? extends MobEntity> villains = world.getEntitiesByClass(kind, player.getBoundingBox().expand(60.0), MobEntity::isAlive);
            context.assertTrue(villains.size() == count, "there should be " + count + ", not " + villains.size());
            context.assertTrue(villains.stream().allMatch(MobEntity::isPersistent), "they stay for the camera");
            context.assertTrue(villains.stream().allMatch(villain -> villain.getTarget() == player), "they are after the player");
            run(player, "wiz boss dismiss");
            context.assertTrue(world.getEntitiesByClass(kind, player.getBoundingBox().expand(60.0), MobEntity::isAlive).isEmpty(), "and gone again");
            ChunkPos.stream(player.getChunkPos(), 3).forEach(chunk -> world.setChunkForced(chunk.x, chunk.z, false));
            TestPlayers.leave(player);
        }));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1200, batchId = "cinematic_sky")
    public void theSkyGlidesAndStaysAndComesBack(TestContext context) {
        ServerWorld world = context.getWorld().getServer().getOverworld();
        ServerPlayerEntity player = TestPlayers.join(context);
        GameRules rules = world.getGameRules();
        boolean weatherBefore = rules.getBoolean(GameRules.DO_WEATHER_CYCLE);
        rules.get(GameRules.DO_DAYLIGHT_CYCLE).set(true, world.getServer());
        world.setTimeOfDay(3 * DAY + 1000L);
        // Lightning only strikes where the world is loaded.
        ChunkPos.stream(player.getChunkPos(), 5).forEach(chunk -> world.setChunkForced(chunk.x, chunk.z, true));
        run(player, "wiz cinematic starry_night");
        int[] lightning = {0};
        context.runAtTick(20, () -> context.assertTrue(world.getTimeOfDay() < 3 * DAY + 1000L && world.getTimeOfDay() > 2 * DAY + 18_000L, "it glides back, the shorter way"));
        int arrived = CinematicSky.GLIDE_TICKS + 10;
        context.runAtTick(arrived, () -> context.assertTrue(world.getTimeOfDay() == 2 * DAY + 18_000L, "it is midnight, not " + world.getTimeOfDay()));
        context.runAtTick(arrived + 5, () -> {
            context.assertTrue(world.getTimeOfDay() == 2 * DAY + 18_000L, "and stays midnight");
            run(player, "wiz cinematic storm");
        });
        context.runAtEveryTick(() -> lightning[0] += world.getEntitiesByType(EntityType.LIGHTNING_BOLT, bolt -> true).size());
        context.runAtTick(2 * arrived + 200, () -> {
            context.assertTrue(world.isThundering() && world.isRaining(), "it storms");
            context.assertTrue(world.getTimeOfDay() % DAY == 12_500L, "at dusk");
            context.assertTrue(lightning[0] > 0, "there was lightning");
            context.assertTrue(player.getHealth() == player.getMaxHealth(), "that hurts nobody");
            run(player, "wiz cinematic end");
            context.assertTrue(rules.getBoolean(GameRules.DO_DAYLIGHT_CYCLE), "the sun moves again");
            context.assertTrue(rules.getBoolean(GameRules.DO_WEATHER_CYCLE) == weatherBefore, "and the weather is as free as before");
            context.assertTrue(!world.getLevelProperties().isRaining(), "the rain has ended");
            world.setTimeOfDay(1000L);
            ChunkPos.stream(player.getChunkPos(), 5).forEach(chunk -> world.setChunkForced(chunk.x, chunk.z, false));
            TestPlayers.leave(player);
            context.complete();
        });
    }

    private static void run(ServerPlayerEntity player, String command) {
        try {
            player.server.getCommandManager().getDispatcher().execute(command, player.getCommandSource().withLevel(2));
        } catch (CommandSyntaxException e) {
            throw new AssertionError(command + ": " + e.getMessage(), e);
        }
    }
}
