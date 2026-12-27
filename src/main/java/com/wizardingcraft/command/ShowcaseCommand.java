package com.wizardingcraft.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.wizardingcraft.showcase.CinematicMood;
import com.wizardingcraft.showcase.CinematicSky;
import com.wizardingcraft.showcase.Encounter;
import com.wizardingcraft.showcase.Kit;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.Difficulty;

import java.util.Collection;
import java.util.List;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/** {@code /wiz kit}, {@code /wiz boss} and {@code /wiz cinematic}: what makes filming easy. */
final class ShowcaseCommand {
    private static final String WHO = "players";
    private static final String TO_NORMAL = "/difficulty normal";
    private static final String TO_SURVIVAL = "/gamemode survival";

    private ShowcaseCommand() {
    }

    static ArgumentBuilder<ServerCommandSource, ?> kitBranch() {
        LiteralArgumentBuilder<ServerCommandSource> branch = literal("kit");
        for (Kit kit : Kit.values()) {
            branch.then(literal(kit.asString()).executes(context -> give(context.getSource(), List.of(context.getSource().getPlayerOrThrow()), kit))
                    .then(argument(WHO, EntityArgumentType.players()).executes(context -> give(context.getSource(), EntityArgumentType.getPlayers(context, WHO), kit))));
        }
        return branch;
    }

    static ArgumentBuilder<ServerCommandSource, ?> bossBranch() {
        LiteralArgumentBuilder<ServerCommandSource> spawn = literal("spawn");
        for (Encounter encounter : Encounter.values()) {
            spawn.then(literal(encounter.asString()).executes(context -> begin(context.getSource(), encounter)));
        }
        return literal("boss").then(spawn).then(literal("dismiss").executes(context -> dismiss(context.getSource())));
    }

    static ArgumentBuilder<ServerCommandSource, ?> cinematicBranch() {
        LiteralArgumentBuilder<ServerCommandSource> branch = literal("cinematic");
        for (CinematicMood mood : CinematicMood.values()) {
            branch.then(literal(mood.asString()).executes(context -> begin(context.getSource(), mood)));
        }
        return branch.then(literal("end").executes(context -> end(context.getSource())));
    }

    private static int give(ServerCommandSource source, Collection<ServerPlayerEntity> players, Kit kit) {
        for (ServerPlayerEntity player : players) {
            kit.give(player);
            source.sendFeedback(() -> Text.translatable("command.wizardingcraft.kit." + kit.asString(), player.getDisplayName()), true);
        }
        return players.size();
    }

    private static int begin(ServerCommandSource source, Encounter encounter) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        if (source.getWorld().getDifficulty() == Difficulty.PEACEFUL) {
            // They would be gone in the same moment.
            source.sendError(Text.translatable("command.wizardingcraft.boss.peaceful", click("boss.peaceful.change", TO_NORMAL)));
            return 0;
        }
        encounter.begin(player);
        source.sendFeedback(() -> Text.translatable("command.wizardingcraft.boss." + encounter.asString()), true);
        if (player.isInCreativeMode() || player.isSpectator()) {
            source.sendFeedback(() -> Text.translatable("command.wizardingcraft.boss.harmless", click("boss.harmless.change", TO_SURVIVAL)).formatted(Formatting.GRAY), false);
        }
        return Command.SINGLE_SUCCESS;
    }

    private static Text click(String name, String command) {
        return Text.translatable("command.wizardingcraft." + name).styled(style -> style.withColor(Formatting.YELLOW)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.translatable("command.wizardingcraft.click", command))));
    }

    private static int dismiss(ServerCommandSource source) throws CommandSyntaxException {
        int gone = Encounter.dismissAll(source.getPlayerOrThrow());
        String news = gone == 0 ? "nobody" : gone == 1 ? "dismissed.one" : "dismissed";
        source.sendFeedback(() -> Text.translatable("command.wizardingcraft.boss." + news, gone), true);
        return gone;
    }

    private static int begin(ServerCommandSource source, CinematicMood mood) {
        CinematicSky.get(source.getServer()).begin(source.getServer(), mood);
        source.sendFeedback(() -> Text.translatable("command.wizardingcraft.cinematic." + mood.asString()), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int end(ServerCommandSource source) {
        if (!CinematicSky.get(source.getServer()).end(source.getServer())) {
            source.sendError(Text.translatable("command.wizardingcraft.cinematic.nothing"));
            return 0;
        }
        source.sendFeedback(() -> Text.translatable("command.wizardingcraft.cinematic.end"), true);
        return Command.SINGLE_SUCCESS;
    }
}
