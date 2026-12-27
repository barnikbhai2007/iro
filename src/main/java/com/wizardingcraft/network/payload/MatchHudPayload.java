package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.galeball.MatchAnnouncement;
import com.wizardingcraft.galeball.MatchPhase;
import com.wizardingcraft.order.MagicOrder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.MathHelper;

import java.util.Optional;

/**
 * Server to client: the Galeball scoreboard.
 *
 * @param ticksRemaining     time left in the current phase
 * @param straystarProximity 0 when the Straystar is out of earshot, rising to 1 within reach
 * @param announcement       a banner to show once, if anything just happened
 */
public record MatchHudPayload(
        MatchPhase phase,
        Side home,
        Side away,
        int ticksRemaining,
        float straystarProximity,
        Optional<MatchAnnouncement> announcement) implements CustomPayload {

    public static final Id<MatchHudPayload> ID = new Id<>(WizardingCraft.id("match_hud"));
    public static final PacketCodec<RegistryByteBuf, MatchHudPayload> CODEC = PacketCodec.tuple(
            MatchPhase.PACKET_CODEC, MatchHudPayload::phase,
            Side.PACKET_CODEC, MatchHudPayload::home,
            Side.PACKET_CODEC, MatchHudPayload::away,
            PacketCodecs.VAR_INT, MatchHudPayload::ticksRemaining,
            PacketCodecs.FLOAT, MatchHudPayload::straystarProximity,
            PacketCodecs.optional(MatchAnnouncement.PACKET_CODEC), MatchHudPayload::announcement,
            MatchHudPayload::new);

    /** One team and its score. */
    public record Side(MagicOrder order, int score) {
        public static final PacketCodec<ByteBuf, Side> PACKET_CODEC = PacketCodec.tuple(
                MagicOrder.PACKET_CODEC, Side::order,
                PacketCodecs.VAR_INT, Side::score,
                Side::new);
    }

    public MatchHudPayload {
        ticksRemaining = Math.max(0, ticksRemaining);
        straystarProximity = MathHelper.clamp(straystarProximity, 0.0F, 1.0F);
    }

    @Override
    public Id<MatchHudPayload> getId() {
        return ID;
    }
}
