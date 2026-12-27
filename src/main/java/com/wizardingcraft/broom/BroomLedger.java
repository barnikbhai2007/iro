package com.wizardingcraft.broom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wizardingcraft.WizardingCraft;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.util.Uuids;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Remembers the brooms that somebody has ridden. A broom can be called from anywhere, even out of a part of the world
 * that is not loaded. The one left behind there finds out about it here when it is loaded again, and goes.
 */
public final class BroomLedger extends PersistentState {
    private static final String STORAGE_ID = WizardingCraft.MOD_ID + "_brooms";
    private static final Type<BroomLedger> TYPE = new Type<>(BroomLedger::new, BroomLedger::fromNbt, null);

    /**
     * What is known about one broom.
     *
     * @param calls how often it has been called from out of sight
     * @param isOut whether it floats around somewhere, rather than lying in somebody's bag
     */
    public record Entry(BroomKind kind, Optional<Text> name, int calls, boolean isOut) {
        private static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BroomKind.CODEC.fieldOf("kind").forGetter(Entry::kind),
                TextCodecs.CODEC.optionalFieldOf("name").forGetter(Entry::name),
                Codec.INT.optionalFieldOf("calls", 0).forGetter(Entry::calls),
                Codec.BOOL.optionalFieldOf("out", false).forGetter(Entry::isOut)
        ).apply(instance, Entry::new));
    }

    private static final Codec<Map<UUID, Entry>> BROOMS = Codec.unboundedMap(Uuids.STRING_CODEC, Entry.CODEC);

    private final Map<UUID, Entry> brooms = new HashMap<>();

    public static BroomLedger get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, STORAGE_ID);
    }

    /** Notes that a broom is out and about. */
    void out(BroomEntity broom) {
        put(broom.getUuid(), new Entry(broom.kind(), Optional.ofNullable(broom.getCustomName()), broom.calls(), true));
    }

    /** Notes that a broom has been taken away or broken. */
    void gone(BroomEntity broom) {
        Entry entry = brooms.get(broom.getUuid());
        if (entry != null && entry.calls == broom.calls()) {
            put(broom.getUuid(), new Entry(entry.kind, entry.name, entry.calls, false));
        }
    }

    /** What is known of a broom that is out somewhere. */
    Optional<Entry> whereabouts(UUID broom) {
        return Optional.ofNullable(brooms.get(broom)).filter(Entry::isOut);
    }

    int calls(UUID broom) {
        Entry entry = brooms.get(broom);
        return entry == null ? 0 : entry.calls;
    }

    boolean isOutdated(UUID broom, int calls) {
        return calls(broom) > calls;
    }

    /** Makes every copy of a broom that is out there an old one. */
    void recall(UUID broom) {
        Entry entry = brooms.get(broom);
        if (entry != null) {
            put(broom, new Entry(entry.kind, entry.name, entry.calls + 1, entry.isOut));
        }
    }

    private void put(UUID broom, Entry entry) {
        // Nothing needs to be known about a broom in a bag that never left a copy behind.
        if (entry.isOut || entry.calls > 0) {
            brooms.put(broom, entry);
        } else {
            brooms.remove(broom);
        }
        markDirty();
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        BROOMS.encodeStart(registries.getOps(NbtOps.INSTANCE), brooms)
                .resultOrPartial(problem -> WizardingCraft.LOGGER.error("Could not save every broom: {}", problem))
                .ifPresent(saved -> nbt.put("brooms", saved));
        return nbt;
    }

    private static BroomLedger fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        BroomLedger ledger = new BroomLedger();
        BROOMS.parse(registries.getOps(NbtOps.INSTANCE), nbt.getCompound("brooms"))
                .resultOrPartial(problem -> WizardingCraft.LOGGER.error("Could not load every broom: {}", problem))
                .ifPresent(ledger.brooms::putAll);
        return ledger;
    }
}
