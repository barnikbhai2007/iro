package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.order.MagicOrder;
import com.wizardingcraft.spell.SpellCooldown;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Server to client: a player's own wizard data, plus the shared Order points.
 *
 * <p>Cooldowns travel as ticks remaining, so the client never has to agree with the server about
 * world time.
 */
public record SyncWizardDataPayload(
        Optional<MagicOrder> order,
        float mana,
        float maxMana,
        Set<Identifier> knownSpells,
        Identifier selectedSpell,
        List<Identifier> favoriteSpells,
        Map<Identifier, Cooldown> cooldowns,
        Map<MagicOrder, Integer> orderPoints,
        Optional<UUID> boundBroom,
        Optional<UUID> boundWand) implements CustomPayload {

    public static final Id<SyncWizardDataPayload> ID = new Id<>(WizardingCraft.id("sync_wizard_data"));
    public static final PacketCodec<RegistryByteBuf, SyncWizardDataPayload> CODEC =
            PacketCodec.of(SyncWizardDataPayload::write, SyncWizardDataPayload::read);

    private static final PacketCodec<ByteBuf, Optional<MagicOrder>> ORDER = PacketCodecs.optional(MagicOrder.PACKET_CODEC);
    private static final PacketCodec<ByteBuf, List<Identifier>> SPELLS = Identifier.PACKET_CODEC.collect(PacketCodecs.toList());
    private static final PacketCodec<ByteBuf, Map<Identifier, Cooldown>> COOLDOWNS =
            PacketCodecs.map(HashMap::new, Identifier.PACKET_CODEC, Cooldown.PACKET_CODEC);
    private static final PacketCodec<ByteBuf, Map<MagicOrder, Integer>> POINTS =
            PacketCodecs.map(HashMap::new, MagicOrder.PACKET_CODEC, PacketCodecs.VAR_INT);
    private static final PacketCodec<ByteBuf, Optional<UUID>> BOUND = PacketCodecs.optional(Uuids.PACKET_CODEC);

    /** A spell at rest. The total length lets the wheel draw how much of it has passed. */
    public record Cooldown(int remainingTicks, int totalTicks) {
        public static final PacketCodec<ByteBuf, Cooldown> PACKET_CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, Cooldown::remainingTicks,
                PacketCodecs.VAR_INT, Cooldown::totalTicks,
                Cooldown::new);
    }

    public SyncWizardDataPayload {
        knownSpells = Set.copyOf(knownSpells);
        favoriteSpells = List.copyOf(favoriteSpells);
        cooldowns = Map.copyOf(cooldowns);
        orderPoints = Map.copyOf(orderPoints);
    }

    public static SyncWizardDataPayload of(WizardData data, Map<MagicOrder, Integer> orderPoints, long now) {
        Map<Identifier, Cooldown> active = new HashMap<>();
        for (Map.Entry<Identifier, SpellCooldown> entry : data.cooldowns().entrySet()) {
            SpellCooldown cooldown = entry.getValue();
            if (cooldown.isActive(now)) {
                active.put(entry.getKey(), new Cooldown(cooldown.remaining(now), cooldown.durationTicks()));
            }
        }
        return new SyncWizardDataPayload(data.order(), data.mana(), data.maxMana(), data.knownSpells(),
                data.selectedSpell(), data.favoriteSpells(), active, orderPoints, data.boundBroom(), data.boundWand());
    }

    private void write(RegistryByteBuf buf) {
        ORDER.encode(buf, order);
        buf.writeFloat(mana);
        buf.writeFloat(maxMana);
        SPELLS.encode(buf, List.copyOf(knownSpells));
        Identifier.PACKET_CODEC.encode(buf, selectedSpell);
        SPELLS.encode(buf, favoriteSpells);
        COOLDOWNS.encode(buf, cooldowns);
        POINTS.encode(buf, orderPoints);
        BOUND.encode(buf, boundBroom);
        BOUND.encode(buf, boundWand);
    }

    private static SyncWizardDataPayload read(RegistryByteBuf buf) {
        return new SyncWizardDataPayload(
                ORDER.decode(buf),
                buf.readFloat(),
                buf.readFloat(),
                Set.copyOf(SPELLS.decode(buf)),
                Identifier.PACKET_CODEC.decode(buf),
                SPELLS.decode(buf),
                COOLDOWNS.decode(buf),
                POINTS.decode(buf),
                BOUND.decode(buf),
                BOUND.decode(buf));
    }

    @Override
    public Id<SyncWizardDataPayload> getId() {
        return ID;
    }
}
