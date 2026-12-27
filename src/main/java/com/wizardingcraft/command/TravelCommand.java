package com.wizardingcraft.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.wizardingcraft.travel.TidegateTravel;
import com.wizardingcraft.world.SkerryRealm;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import static net.minecraft.server.command.CommandManager.literal;

/** {@code /wiz tp}: straight to the places of the Skerry, and home again. */
final class TravelCommand {
    private TravelCommand() {
    }

    static ArgumentBuilder<ServerCommandSource, ?> branch() {
        LiteralArgumentBuilder<ServerCommandSource> branch = literal("tp");
        for (SkerryRealm.Place place : SkerryRealm.Place.values()) {
            branch.then(literal(place.key()).executes(context -> travel(context.getSource(), place)));
        }
        return branch.then(literal("home").executes(context -> goHome(context.getSource())));
    }

    private static int travel(ServerCommandSource source, SkerryRealm.Place place) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        if (!TidegateTravel.sail(player, place)) {
            source.sendError(Text.translatable("command.wizardingcraft.tp.no_realm"));
            return 0;
        }
        source.sendFeedback(() -> Text.translatable("command.wizardingcraft.tp." + place.key()), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int goHome(ServerCommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        if (!player.getServerWorld().getRegistryKey().equals(SkerryRealm.WORLD)) {
            source.sendError(Text.translatable("command.wizardingcraft.tp.not_away"));
            return 0;
        }
        TidegateTravel.sailHome(player);
        source.sendFeedback(() -> Text.translatable("command.wizardingcraft.tp.home"), true);
        return Command.SINGLE_SUCCESS;
    }
}
