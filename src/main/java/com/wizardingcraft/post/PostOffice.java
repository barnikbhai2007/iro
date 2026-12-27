package com.wizardingcraft.post;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

import java.util.ArrayList;
import java.util.List;

/** All puffins that are in the air at the moment, with what they carry. Saved, so that no letter is ever lost. */
public final class PostOffice extends PersistentState {
    private static final String STORAGE_ID = WizardingCraft.MOD_ID + "_post";
    private static final String FLIGHTS_KEY = "flights";
    private static final Type<PostOffice> TYPE = new Type<>(PostOffice::new, PostOffice::fromNbt, (DataFixTypes) null);

    private final List<PostFlight> flights = new ArrayList<>();

    public static PostOffice get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, STORAGE_ID);
    }

    public void add(PostFlight flight) {
        flights.add(flight);
        markDirty();
    }

    /** Takes out all that are due. */
    public List<PostFlight> takeDue(long now) {
        List<PostFlight> due = flights.stream().filter(flight -> flight.landsAt() <= now).toList();
        if (!due.isEmpty()) {
            flights.removeAll(due);
            markDirty();
        }
        return due;
    }

    public List<PostFlight> flights() {
        return List.copyOf(flights);
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        nbt.put(FLIGHTS_KEY, PostFlight.CODEC.listOf().encodeStart(RegistryOps.of(NbtOps.INSTANCE, registries), flights).getOrThrow());
        return nbt;
    }

    private static PostOffice fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        PostOffice office = new PostOffice();
        for (NbtElement entry : nbt.getList(FLIGHTS_KEY, NbtElement.COMPOUND_TYPE)) {
            PostFlight.CODEC.parse(RegistryOps.of(NbtOps.INSTANCE, registries), entry)
                    .resultOrPartial(problem -> WizardingCraft.LOGGER.warn("Skipping a letter that cannot be read: {}", problem))
                    .ifPresent(office.flights::add);
        }
        return office;
    }
}
