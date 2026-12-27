package com.wizardingcraft.gametest;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.house.House;
import com.wizardingcraft.house.HouseClothes;
import com.wizardingcraft.house.HousePointsState;
import com.wizardingcraft.sorting.SortingService;
import com.wizardingcraft.travel.Tidewell;
import com.wizardingcraft.travel.TidewellNetwork;
import com.wizardingcraft.travel.TidewellTravelService;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Sorting, House points and tidewell travel. */
public final class SkerrywickServiceTests implements FabricGameTest {
    private static final List<Integer> TIDE_ANSWERS = List.of(3, 2, 0, 1, 2);
    private static final List<Integer> KILN_ANSWERS = List.of(0, 1, 3, 2, 0);

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 300)
    public void answersOnlyCountDuringACeremony(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        SortingService.handleAnswers(player, TIDE_ANSWERS);
        context.runAtTick(70, () -> {
            context.assertEquals(WizardDataManager.get(player).house(), Optional.empty(), "House without a ceremony");
            SortingService.beginCeremony(player, player.getEyePos());
            SortingService.handleAnswers(player, List.of(0, 0, 0, 0, 9));
            SortingService.handleAnswers(player, TIDE_ANSWERS);
            // The lantern has made up its mind.
            SortingService.handleAnswers(player, KILN_ANSWERS);
            context.assertEquals(WizardDataManager.get(player).house(), Optional.empty(), "House while the drums roll");
        });
        context.runAtTick(140, () -> {
            context.assertEquals(WizardDataManager.get(player).house(), Optional.of(House.TIDE), "House after the ceremony");
            context.assertEquals(HouseClothes.worn(player.getEquippedStack(EquipmentSlot.CHEST)), House.TIDE, "robes after the ceremony");
            TestPlayers.leave(player);
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void housePointsStayInRangeAndAreSaved(TestContext context) {
        MinecraftServer server = context.getWorld().getServer();
        context.assertEquals(HousePointsState.set(server, House.BRIAR, 250), 250, "points after set");
        context.assertEquals(HousePointsState.add(server, House.BRIAR, -900), 0, "points after a large deduction");
        context.assertEquals(HousePointsState.add(server, House.BRIAR, Integer.MAX_VALUE), HousePointsState.MAX_POINTS,
                "points after a huge award");
        context.assertTrue(HousePointsState.get(server).isDirty(), "points should be marked for saving");

        NbtCompound saved = HousePointsState.get(server).writeNbt(new NbtCompound(), server.getRegistryManager());
        context.assertEquals(saved.getInt("briar"), HousePointsState.MAX_POINTS, "saved points");
        HousePointsState.set(server, House.BRIAR, 0);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void tidewellsCarryOnlyThoseWhoKnowTheWay(TestContext context) {
        MinecraftServer server = context.getWorld().getServer();
        TidewellNetwork network = TidewellNetwork.get(server);
        ServerPlayerEntity player = TestPlayers.join(context);
        Tidewell here = well(context, "Here", player.getBlockPos());
        Tidewell there = well(context, "There", player.getBlockPos().add(40, 5, 0));
        network.put(here);
        network.put(there);
        Vec3d start = player.getPos();

        TidewellTravelService.travel(player, there.id());
        context.assertEquals(player.getPos(), start, "position without stepping into a well");

        TidewellTravelService.enter(player, here);
        TidewellTravelService.travel(player, there.id());
        context.assertEquals(player.getPos(), start, "position after choosing an unknown well");

        WizardDataManager.update(player, data -> data.withTidewell(there.id()));
        TidewellTravelService.travel(player, there.id());
        context.assertEquals(player.getPos(), there.arrivalPos(), "position after travelling");

        TidewellTravelService.travel(player, here.id());
        context.assertEquals(player.getPos(), there.arrivalPos(), "position after trying to travel twice");

        network.remove(here.id());
        network.remove(there.id());
        TestPlayers.leave(player);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void leavingClosesWhateverWasOpen(TestContext context) {
        MinecraftServer server = context.getWorld().getServer();
        TidewellNetwork network = TidewellNetwork.get(server);
        ServerPlayerEntity player = TestPlayers.join(context);
        Tidewell here = well(context, "Here", player.getBlockPos());
        Tidewell there = well(context, "There", player.getBlockPos().add(40, 5, 0));
        network.put(here);
        network.put(there);
        WizardDataManager.update(player, data -> data.withTidewell(there.id()));
        SortingService.beginCeremony(player, player.getEyePos());
        TidewellTravelService.enter(player, here);

        // A dropped connection is reported from a network thread, not from the server's own.
        CompletableFuture.runAsync(() ->
                ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(player.networkHandler, server)).join();

        context.runAtTick(3, () -> {
            SortingService.handleAnswers(player, TIDE_ANSWERS);
            context.assertEquals(WizardDataManager.get(player).house(), Optional.empty(), "House after leaving mid-ceremony");
            Vec3d before = player.getPos();
            TidewellTravelService.travel(player, there.id());
            context.assertEquals(player.getPos(), before, "position after leaving an open well");

            network.remove(here.id());
            network.remove(there.id());
            TestPlayers.leave(player);
            context.complete();
        });
    }

    private static Tidewell well(TestContext context, String name, BlockPos pool) {
        return new Tidewell(UUID.randomUUID(), name, context.getWorld().getRegistryKey(), pool, pool.east(), 90.0F);
    }
}
