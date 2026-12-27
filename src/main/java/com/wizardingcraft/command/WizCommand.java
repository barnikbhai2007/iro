package com.wizardingcraft.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.wizardingcraft.galeball.GaleballFields;
import com.wizardingcraft.world.academy.AcademySite;
import com.wizardingcraft.world.build.Constructions;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import static net.minecraft.server.command.CommandManager.literal;

/** The {@code /wiz} command and its branches. */
public final class WizCommand {
    /** Whoever may use cheats. */
    private static final int OPERATOR = 2;

    private WizCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> dispatcher.register(literal("wiz")
                .requires(source -> source.hasPermissionLevel(OPERATOR))
                .then(literal("spawn")
                        .then(literal("academy").executes(context -> spawnAcademy(context.getSource())))
                        .then(literal("field").executes(context -> spawnField(context.getSource()))))
                .then(GaleballCommand.branch())));
    }

    private static int spawnAcademy(ServerCommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        if (Constructions.isBusy()) {
            source.sendError(Text.translatable("command.wizardingcraft.spawn.busy"));
            return 0;
        }
        source.sendFeedback(() -> Text.translatable("command.wizardingcraft.spawn.academy"), true);
        AcademySite.raise(player, () -> source.sendFeedback(() -> Text.translatable("command.wizardingcraft.spawn.academy.done"), false));
        return Command.SINGLE_SUCCESS;
    }

    private static int spawnField(ServerCommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        if (Constructions.isBusy()) {
            source.sendError(Text.translatable("command.wizardingcraft.spawn.busy"));
            return 0;
        }
        source.sendFeedback(() -> Text.translatable("command.wizardingcraft.spawn.field"), true);
        GaleballFields.raise(player.getServerWorld(), player.getBlockPos(), player.getHorizontalFacing(),
                () -> source.sendFeedback(() -> Text.translatable("command.wizardingcraft.spawn.field.done"), false));
        return Command.SINGLE_SUCCESS;
    }
}
