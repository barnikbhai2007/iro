package com.wizardingcraft.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.entity.Entity;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

import java.util.UUID;

/** Survival players that go through the real join, respawn and leave code without a real client. */
final class TestPlayers {
    private TestPlayers() {
    }

    static ServerPlayerEntity join(TestContext context) {
        UUID id = UUID.randomUUID();
        return join(context, new GameProfile(id, "test-" + id.toString().substring(0, 8)));
    }

    static ServerPlayerEntity join(TestContext context, GameProfile profile) {
        MinecraftServer server = context.getWorld().getServer();
        // As on an ordinary server. The one for tests has it switched off.
        server.setPvpEnabled(true);
        ConnectedClientData client = ConnectedClientData.createDefault(profile, false);
        ServerPlayerEntity player = new ServerPlayerEntity(server, context.getWorld(), profile, client.syncedOptions());
        ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerManager().onPlayerConnect(connection, player, client);

        player.changeGameMode(GameMode.SURVIVAL);
        Vec3d stand = Vec3d.ofBottomCenter(context.getAbsolutePos(new BlockPos(1, 2, 1)));
        player.refreshPositionAndAngles(stand.x, stand.y, stand.z, 0.0F, 0.0F);
        return player;
    }

    static ServerPlayerEntity dieAndRespawn(ServerPlayerEntity player) {
        player.kill();
        return player.server.getPlayerManager().respawnPlayer(player, false, Entity.RemovalReason.KILLED);
    }

    /** Leaves the server, which saves the player to disk. */
    static void leave(ServerPlayerEntity player) {
        player.server.getPlayerManager().remove(player);
    }
}
