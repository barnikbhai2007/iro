package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.network.WizardPacketCodecs;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Server to client: words that pop up in the world, rise a little and fade, such as the damage a dummy took.
 *
 * @param pos     where the words stand
 * @param caption smaller words above them, empty for none
 * @param color   for both, unless a text brings its own
 * @param size    1 for letters a quarter of a block high
 */
public record FloatingTextPayload(Vec3d pos, Text text, Text caption, int color, float size, int durationTicks) implements CustomPayload {
    private static final int MAX_DURATION_TICKS = 200;
    private static final float MAX_SIZE = 8.0F;

    public static final Id<FloatingTextPayload> ID = new Id<>(WizardingCraft.id("floating_text"));
    public static final PacketCodec<RegistryByteBuf, FloatingTextPayload> CODEC = PacketCodec.tuple(
            WizardPacketCodecs.VEC3D, FloatingTextPayload::pos,
            TextCodecs.UNLIMITED_REGISTRY_PACKET_CODEC, FloatingTextPayload::text,
            TextCodecs.UNLIMITED_REGISTRY_PACKET_CODEC, FloatingTextPayload::caption,
            PacketCodecs.INTEGER, FloatingTextPayload::color,
            PacketCodecs.FLOAT, FloatingTextPayload::size,
            PacketCodecs.VAR_INT, FloatingTextPayload::durationTicks,
            FloatingTextPayload::new);

    public FloatingTextPayload {
        size = MathHelper.clamp(size, 0.0F, MAX_SIZE);
        durationTicks = MathHelper.clamp(durationTicks, 1, MAX_DURATION_TICKS);
    }

    @Override
    public Id<FloatingTextPayload> getId() {
        return ID;
    }
}
