package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.travel.Tidewell;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/** Server to client: somebody stepped into a lit tidewell and may choose where to go. */
public record OpenTravelChartPayload(UUID here, List<Stop> stops) implements CustomPayload {
    public static final Id<OpenTravelChartPayload> ID = new Id<>(WizardingCraft.id("open_travel_chart"));
    public static final PacketCodec<RegistryByteBuf, OpenTravelChartPayload> CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, OpenTravelChartPayload::here,
            Stop.PACKET_CODEC.collect(PacketCodecs.toList()), OpenTravelChartPayload::stops,
            OpenTravelChartPayload::new);

    /** One well on the chart. */
    public record Stop(UUID id, String name, Identifier world, BlockPos pool) {
        private static final PacketCodec<RegistryByteBuf, Stop> PACKET_CODEC = PacketCodec.tuple(
                Uuids.PACKET_CODEC, Stop::id, PacketCodecs.STRING, Stop::name, Identifier.PACKET_CODEC, Stop::world, BlockPos.PACKET_CODEC, Stop::pool, Stop::new);

        public static Stop of(Tidewell well) {
            return new Stop(well.id(), well.name(), well.dimension().getValue(), well.pool());
        }

        public Text displayName() {
            return Tidewell.nameText(name);
        }
    }

    @Override
    public Id<OpenTravelChartPayload> getId() {
        return ID;
    }
}
