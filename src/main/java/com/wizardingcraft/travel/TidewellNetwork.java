package com.wizardingcraft.travel;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Every tidewell on the server, in all dimensions. Saved with the overworld. */
public final class TidewellNetwork extends PersistentState {
    private static final String STORAGE_ID = WizardingCraft.MOD_ID + "_tidewells";
    private static final String WELLS_KEY = "wells";
    private static final Type<TidewellNetwork> TYPE =
            new Type<>(TidewellNetwork::new, TidewellNetwork::fromNbt, null);

    private final Map<UUID, Tidewell> wells = new LinkedHashMap<>();

    public static TidewellNetwork get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, STORAGE_ID);
    }

    public Optional<Tidewell> find(UUID id) {
        return Optional.ofNullable(wells.get(id));
    }

    public Optional<Tidewell> findAt(RegistryKey<World> dimension, BlockPos pool) {
        return wells.values().stream()
                .filter(well -> well.dimension().equals(dimension) && well.pool().equals(pool))
                .findFirst();
    }

    public Collection<Tidewell> all() {
        return Collections.unmodifiableCollection(wells.values());
    }

    /** Adds a well, or replaces the one with the same id. */
    public void put(Tidewell well) {
        wells.put(well.id(), well);
        markDirty();
    }

    public void remove(UUID id) {
        if (wells.remove(id) != null) {
            markDirty();
        }
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        nbt.put(WELLS_KEY, Tidewell.CODEC.listOf().encodeStart(NbtOps.INSTANCE, List.copyOf(wells.values())).getOrThrow());
        return nbt;
    }

    private static TidewellNetwork fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        TidewellNetwork network = new TidewellNetwork();
        // One unreadable well is skipped rather than losing the whole network.
        for (NbtElement entry : nbt.getList(WELLS_KEY, NbtElement.COMPOUND_TYPE)) {
            Tidewell.CODEC.parse(NbtOps.INSTANCE, entry)
                    .resultOrPartial(problem -> WizardingCraft.LOGGER.warn("Skipping unreadable tidewell: {}", problem))
                    .ifPresent(well -> network.wells.put(well.id(), well));
        }
        return network;
    }
}
