package com.wizardingcraft.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.wizardingcraft.galeball.GaleballField;
import com.wizardingcraft.galeball.GaleballFields;
import com.wizardingcraft.galeball.GaleballMatch;
import com.wizardingcraft.galeball.Matches;
import com.wizardingcraft.house.House;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;
import java.util.Optional;

import static net.minecraft.server.command.CommandManager.literal;

/** {@code /wiz galeball}: starts a match on the closest field, alone or with everybody around, and ends it again. */
final class GaleballCommand {
    /** A field further away than this is not the one that somebody means. */
    private static final double NEAR = 160.0;

    private GaleballCommand() {
    }

    static LiteralArgumentBuilder<ServerCommandSource> branch() {
        LiteralArgumentBuilder<ServerCommandSource> solo = literal("solo").executes(context -> startSolo(context.getSource(), Optional.empty()));
        for (House rival : House.values()) {
            solo.then(literal(rival.asString()).executes(context -> startSolo(context.getSource(), Optional.of(rival))));
        }
        return literal("galeball")
                .then(literal("start")
                        .executes(context -> startSolo(context.getSource(), Optional.empty()))
                        .then(solo)
                        .then(literal("multiplayer").executes(context -> startTogether(context.getSource()))))
                .then(literal("stop").executes(context -> stop(context.getSource())));
    }

    private static int startSolo(ServerCommandSource source, Optional<House> rival) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        Optional<GaleballField> field = findFree(source, player);
        field.ifPresent(free -> tellStart(source, Matches.startSolo(player, free, rival)));
        return field.isPresent() ? Command.SINGLE_SUCCESS : 0;
    }

    private static int startTogether(ServerCommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        Optional<GaleballField> field = findFree(source, player);
        field.ifPresent(free -> {
            List<ServerPlayerEntity> players = player.getServerWorld().getPlayers(other ->
                    !other.isSpectator() && other.isAlive() && free.center().isWithinDistance(other.getPos(), NEAR));
            tellStart(source, Matches.startTogether(players, free));
        });
        return field.isPresent() ? Command.SINGLE_SUCCESS : 0;
    }

    private static int stop(ServerCommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        Optional<GaleballMatch> match = GaleballFields.get(player.getServerWorld()).nearest(player.getPos(), NEAR)
                .flatMap(field -> Matches.on(player.getServerWorld(), field));
        if (match.isEmpty()) {
            source.sendError(Text.translatable("command.wizardingcraft.galeball.none"));
            return 0;
        }
        match.get().close();
        source.sendFeedback(() -> Text.translatable("command.wizardingcraft.galeball.stopped"), true);
        return Command.SINGLE_SUCCESS;
    }

    /** The closest field, if nobody plays there. Otherwise it says what to do about it. */
    private static Optional<GaleballField> findFree(ServerCommandSource source, ServerPlayerEntity player) {
        Optional<GaleballField> field = GaleballFields.get(player.getServerWorld()).nearest(player.getPos(), NEAR);
        if (field.isEmpty()) {
            source.sendError(Text.translatable("command.wizardingcraft.galeball.no_field", link("no_field.build", "/wiz spawn field")));
            return Optional.empty();
        }
        if (Matches.on(player.getServerWorld(), field.get()).isPresent()) {
            source.sendError(Text.translatable("command.wizardingcraft.galeball.running", link("running.stop", "/wiz galeball stop")));
            return Optional.empty();
        }
        return field;
    }

    private static MutableText link(String key, String command) {
        String full = "command.wizardingcraft.galeball." + key;
        return Text.translatable(full).styled(style -> style.withColor(Formatting.GOLD)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.translatable(full + ".hint"))));
    }

    private static void tellStart(ServerCommandSource source, GaleballMatch match) {
        source.sendFeedback(() -> Text.translatable("command.wizardingcraft.galeball.started",
                match.home().house().displayName(), match.away().house().displayName()), true);
    }
}
