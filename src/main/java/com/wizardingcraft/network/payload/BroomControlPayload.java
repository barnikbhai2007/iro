package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.broom.BroomInput;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Client to server: the pilot's controls, sent every tick while flying. */
public record BroomControlPayload(BroomInput input) implements CustomPayload {
    public static final Id<BroomControlPayload> ID = new Id<>(WizardingCraft.id("broom_control"));
    public static final PacketCodec<RegistryByteBuf, BroomControlPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.FLOAT, payload -> payload.input().pitch(),
            PacketCodecs.FLOAT, payload -> payload.input().yaw(),
            PacketCodecs.FLOAT, payload -> payload.input().throttle(),
            PacketCodecs.BOOL, payload -> payload.input().ascend(),
            PacketCodecs.BOOL, payload -> payload.input().boost(),
            (pitch, yaw, throttle, ascend, boost) ->
                    new BroomControlPayload(new BroomInput(pitch, yaw, throttle, ascend, boost)));

    @Override
    public Id<BroomControlPayload> getId() {
        return ID;
    }
}
