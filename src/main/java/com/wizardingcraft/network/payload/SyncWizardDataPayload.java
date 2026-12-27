package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.data.WizardData;
import com.wizardingcraft.house.House;
import com.wizardingcraft.mana.ManaFlow;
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
 * Server to client: a player's own wizard data, plus the shared House points.
 *
 * <p>Cooldowns travel as ticks remaining, so the client never has to agree with the server about
 * world time.
 */
public record SyncWizardDataPayload(
        Optional<House> house,
        float mana,
        float maxMana,
        ManaFlow manaFlow,
        Set<Identifier> knownSpells,
        Identifier selectedSpell,
        List<Identifier> favoriteSpells,
        Map<Identifier, Cooldown> cooldowns,
        Map<House, Integer> housePoints,
        Optional<UUID> boundBroom,
        Optional<UUID> boundWand) implements CustomPayload {

    public static final Id<SyncWizardDataPayload> ID = new Id<>(WizardingCraft.id("sync_wizard_data"));
    public static final PacketCodec<RegistryByteBuf, SyncWizardDataPayload> CODEC =
            PacketCodec.of(SyncWizardDataPayload::write, SyncWizardDataPayload::read);

    private static final PacketCodec<ByteBuf, Optional<House>> HOUSE = PacketCodecs.optional(House.PACKET_CODEC);
    private static final PacketCodec<ByteBuf, List<Identifier>> SPELLS = Identifier.PACKET_CODEC.collect(PacketCodecs.toList());
    private static final PacketCodec<ByteBuf, Map<Identifier, Cooldown>> COOLDOWNS =
            PacketCodecs.map(HashMap::new, Identifier.PACKET_CODEC, Cooldown.PACKET_CODEC);
    private static final PacketCodec<ByteBuf, Map<House, Integer>> POINTS =
            PacketCodecs.map(HashMap::new, House.PACKET_CODEC, PacketCodecs.VAR_INT);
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
        housePoints = Map.copyOf(housePoints);
    }

    public static SyncWizardDataPayload of(WizardData data, ManaFlow manaFlow, Map<House, Integer> housePoints, long now) {
        Map<Identifier, Cooldown> active = new HashMap<>();
        for (Map.Entry<Identifier, SpellCooldown> entry : data.cooldowns().entrySet()) {
            SpellCooldown cooldown = entry.getValue();
            if (cooldown.isActive(now)) {
                active.put(entry.getKey(), new Cooldown(cooldown.remaining(now), cooldown.durationTicks()));
            }
        }
        return new SyncWizardDataPayload(data.house(), data.mana(), data.maxMana(), manaFlow, data.knownSpells(),
                data.selectedSpell(), data.favoriteSpells(), active, housePoints, data.boundBroom(), data.boundWand());
    }

    private void write(RegistryByteBuf buf) {
        HOUSE.encode(buf, house);
        buf.writeFloat(mana);
        buf.writeFloat(maxMana);
        ManaFlow.PACKET_CODEC.encode(buf, manaFlow);
        SPELLS.encode(buf, List.copyOf(knownSpells));
        Identifier.PACKET_CODEC.encode(buf, selectedSpell);
        SPELLS.encode(buf, favoriteSpells);
        COOLDOWNS.encode(buf, cooldowns);
        POINTS.encode(buf, housePoints);
        BOUND.encode(buf, boundBroom);
        BOUND.encode(buf, boundWand);
    }

    private static SyncWizardDataPayload read(RegistryByteBuf buf) {
        return new SyncWizardDataPayload(
                HOUSE.decode(buf),
                buf.readFloat(),
                buf.readFloat(),
                ManaFlow.PACKET_CODEC.decode(buf),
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
