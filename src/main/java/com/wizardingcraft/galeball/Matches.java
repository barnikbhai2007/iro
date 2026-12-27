package com.wizardingcraft.galeball;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.entity.galeball.FlyerEntity;
import com.wizardingcraft.house.House;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** All the matches that are being played. */
public final class Matches {
    private static final Map<Integer, GaleballMatch> RUNNING = new LinkedHashMap<>();
    private static int lastId;

    private Matches() {
    }

    public static void registerLifecycle() {
        ServerTickEvents.END_SERVER_TICK.register(Matches::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            RUNNING.values().forEach(GaleballMatch::close);
            RUNNING.clear();
        });
    }

    private static void tick(MinecraftServer server) {
        if (!RUNNING.isEmpty() && server.getTickManager().shouldTick()) {
            List.copyOf(RUNNING.values()).forEach(GaleballMatch::tick);
            RUNNING.values().removeIf(GaleballMatch::isOver);
        }
    }

    public static Optional<GaleballMatch> byId(int id) {
        return id == 0 ? Optional.empty() : Optional.ofNullable(RUNNING.get(id));
    }

    /** The match that somebody plays in. */
    public static Optional<GaleballMatch> of(Entity somebody) {
        if (somebody instanceof FlyerEntity flyer) {
            return byId(flyer.match());
        }
        return RUNNING.values().stream().filter(match -> match.has(somebody)).findFirst();
    }

    public static Optional<GaleballMatch> on(ServerWorld world, GaleballField field) {
        return RUNNING.values().stream().filter(match -> match.world() == world && match.field().equals(field)).findFirst();
    }

    public static boolean areMates(Entity one, Entity other) {
        return !RUNNING.isEmpty() && of(one).filter(match -> match.areMates(one, other)).isPresent();
    }

    /** One player with computer players for mates, against a whole team of them. */
    public static GaleballMatch startSolo(ServerPlayerEntity player, GaleballField field, Optional<House> rival) {
        Random random = player.getRandom();
        House own = houseOf(player).orElseGet(() -> pick(random, rival.map(List::of).orElse(List.of())));
        House other = rival.filter(house -> house != own).orElseGet(() -> pick(random, List.of(own)));
        GaleballMatch match = open(player.getServerWorld(), field, own, other);
        match.join(player, match.home());
        match.begin();
        return match;
    }

    /**
     * Everybody plays for their own House, as far as that is one of the two with the most players. The others help
     * out wherever somebody is missing.
     */
    public static GaleballMatch startTogether(List<ServerPlayerEntity> players, GaleballField field) {
        ServerPlayerEntity first = players.getFirst();
        Map<House, Integer> numbers = new EnumMap<>(House.class);
        players.forEach(player -> houseOf(player).ifPresent(house -> numbers.merge(house, 1, Integer::sum)));
        List<House> houses = new ArrayList<>(List.of(House.values()));
        shuffle(houses, first.getRandom());
        houses.sort(Comparator.comparingInt(house -> -numbers.getOrDefault(house, 0)));
        GaleballMatch match = open(first.getServerWorld(), field, houses.get(0), houses.get(1));
        List<ServerPlayerEntity> helpers = new ArrayList<>();
        for (ServerPlayerEntity player : players) {
            Optional<House> house = houseOf(player);
            if (house.isPresent() && house.get() == match.home().house()) {
                match.join(player, match.home());
            } else if (house.isPresent() && house.get() == match.away().house()) {
                match.join(player, match.away());
            } else {
                helpers.add(player);
            }
        }
        helpers.forEach(player -> match.join(player, match.sizeOf(match.away()) < match.sizeOf(match.home()) ? match.away() : match.home()));
        match.begin();
        return match;
    }

    /** Somebody rings a bell. In the gateway of a field where nobody plays, that calls everybody who is there to a match. */
    public static void answerBell(ServerPlayerEntity ringer, BlockPos bell) {
        ServerWorld world = ringer.getServerWorld();
        Optional<GaleballField> field = GaleballFields.get(world).all().stream().filter(near -> near.isBell(bell)).findFirst();
        if (field.isEmpty() || ringer.isSpectator() || on(world, field.get()).isPresent()) {
            return;
        }
        Box around = field.get().surroundings();
        List<ServerPlayerEntity> players = world.getPlayers(player -> player == ringer
                || !player.isSpectator() && player.isAlive() && around.contains(player.getPos()));
        players.forEach(player -> player.sendMessage(Text.translatable("message.wizardingcraft.galeball.rings").formatted(Formatting.GOLD), false));
        if (players.size() == 1) {
            startSolo(ringer, field.get(), Optional.empty());
        } else {
            startTogether(players, field.get());
        }
    }

    private static GaleballMatch open(ServerWorld world, GaleballField field, House home, House away) {
        GaleballMatch match = new GaleballMatch(++lastId, world, field, home, away);
        RUNNING.put(lastId, match);
        return match;
    }

    private static Optional<House> houseOf(ServerPlayerEntity player) {
        return WizardDataManager.get(player).house();
    }

    private static House pick(Random random, List<House> butNot) {
        List<House> houses = new ArrayList<>(List.of(House.values()));
        houses.removeAll(butNot);
        return houses.get(random.nextInt(houses.size()));
    }

    private static void shuffle(List<House> houses, Random random) {
        for (int i = houses.size() - 1; i > 0; i--) {
            Collections.swap(houses, i, random.nextInt(i + 1));
        }
    }
}
