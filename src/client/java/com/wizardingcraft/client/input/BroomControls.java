package com.wizardingcraft.client.input;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomInput;
import com.wizardingcraft.network.payload.BroomControlPayload;
import com.wizardingcraft.network.payload.CallBroomPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import org.jetbrains.annotations.Nullable;

/** Flies the player's own broom. The keys are read before anything moves, so that the broom answers in the same tick. */
public final class BroomControls {
    private BroomControls() {
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.isPaused()) {
            return;
        }
        BroomEntity broom = broomOf(client);
        if (broom != null) {
            BroomInput input = read(client.options, player);
            broom.steer(input);
            if (ClientPlayNetworking.canSend(BroomControlPayload.ID)) {
                ClientPlayNetworking.send(new BroomControlPayload(input));
            }
        }
        boolean whistles = false;
        while (WizardKeybinds.CALL_BROOM.wasPressed()) {
            whistles = true;
        }
        if (whistles && broom == null && ClientPlayNetworking.canSend(CallBroomPayload.ID)) {
            ClientPlayNetworking.send(CallBroomPayload.INSTANCE);
        }
    }

    private static BroomInput read(GameOptions keys, ClientPlayerEntity player) {
        float throttle = (keys.forwardKey.isPressed() ? 1.0F : 0.0F) - (keys.backKey.isPressed() ? 1.0F : 0.0F);
        return new BroomInput(player.getPitch(), player.getYaw(), throttle, keys.jumpKey.isPressed(), keys.sprintKey.isPressed());
    }

    /** The broom this client's player is flying. */
    public static @Nullable BroomEntity broomOf(MinecraftClient client) {
        return client.player != null && client.player.getVehicle() instanceof BroomEntity broom
                && broom.getControllingPassenger() == client.player ? broom : null;
    }
}
