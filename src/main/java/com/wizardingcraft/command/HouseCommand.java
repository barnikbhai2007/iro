package com.wizardingcraft.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.wizardingcraft.house.House;
import com.wizardingcraft.house.HouseClothes;
import com.wizardingcraft.house.HousePointsState;
import com.wizardingcraft.house.HouseStandings;
import com.wizardingcraft.sorting.SortingService;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/** {@code /wiz kindle} and {@code /wiz house}: the ceremony without a lantern, Houses and their points. */
final class HouseCommand {
    private static final String WHO = "players";
    private static final String AMOUNT = "amount";

    private HouseCommand() {
    }

    static ArgumentBuilder<ServerCommandSource, ?> kindleBranch() {
        return literal("kindle")
                .executes(context -> kindle(List.of(context.getSource().getPlayerOrThrow())))
                .then(argument(WHO, EntityArgumentType.players()).executes(context -> kindle(EntityArgumentType.getPlayers(context, WHO))));
    }

    static ArgumentBuilder<ServerCommandSource, ?> branch() {
        return literal("house")
                .executes(context -> standings(context.getSource()))
                .then(eachHouse(literal("set"), house -> literal(house.asString())
                        .executes(context -> join(context.getSource(), List.of(context.getSource().getPlayerOrThrow()), house))
                        .then(argument(WHO, EntityArgumentType.players())
                                .executes(context -> join(context.getSource(), EntityArgumentType.getPlayers(context, WHO), house)))))
                .then(eachHouse(literal("points").executes(context -> standings(context.getSource())), house -> literal(house.asString())
                        .then(literal("add").then(argument(AMOUNT, IntegerArgumentType.integer(-HousePointsState.MAX_POINTS, HousePointsState.MAX_POINTS))
                                .executes(context -> change(context, house, true))))
                        .then(literal("set").then(argument(AMOUNT, IntegerArgumentType.integer(0, HousePointsState.MAX_POINTS))
                                .executes(context -> change(context, house, false))))));
    }

    private static <B extends ArgumentBuilder<ServerCommandSource, B>> B eachHouse(B parent, Function<House, ArgumentBuilder<ServerCommandSource, ?>> branch) {
        for (House house : House.values()) {
            parent.then(branch.apply(house));
        }
        return parent;
    }

    private static int kindle(Collection<ServerPlayerEntity> players) {
        players.forEach(player -> SortingService.beginCeremony(player, player.getEyePos().add(player.getRotationVector().multiply(1.2))));
        return players.size();
    }

    private static int join(ServerCommandSource source, Collection<ServerPlayerEntity> players, House house) {
        for (ServerPlayerEntity player : players) {
            SortingService.joinHouse(player, house);
            HouseClothes.dress(player, house);
            source.sendFeedback(() -> Text.translatable("command.wizardingcraft.house.set", player.getDisplayName(), house.displayName()), true);
        }
        return players.size();
    }

    private static int change(CommandContext<ServerCommandSource> context, House house, boolean adds) {
        HousePointsState points = HousePointsState.get(context.getSource().getServer());
        int amount = IntegerArgumentType.getInteger(context, AMOUNT);
        if (adds) {
            HousePointsState.add(context.getSource().getServer(), house, amount);
        } else {
            HousePointsState.set(context.getSource().getServer(), house, amount);
        }
        context.getSource().sendFeedback(() -> HouseStandings.line(points, house), true);
        return points.total(house);
    }

    private static int standings(ServerCommandSource source) {
        HousePointsState points = HousePointsState.get(source.getServer());
        MutableText news = Text.translatable("house.wizardingcraft.standings");
        for (House house : HouseStandings.ranking(points)) {
            news.append("\n").append(HouseStandings.line(points, house));
        }
        source.sendFeedback(() -> news, false);
        return points.total(HouseStandings.ranking(points).getFirst());
    }
}
