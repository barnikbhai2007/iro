package com.wizardingcraft.house;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.data.WizardDataManager;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.PersistentState;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** World-wide House points, saved with the overworld. */
public final class HousePointsState extends PersistentState {
    public static final int MAX_POINTS = 999_999;

    private static final String STORAGE_ID = WizardingCraft.MOD_ID + "_house_points";
    private static final Type<HousePointsState> TYPE =
            new Type<>(HousePointsState::new, HousePointsState::fromNbt, null);

    private final Map<House, Integer> points = new EnumMap<>(House.class);

    public HousePointsState() {
        for (House house : House.values()) {
            points.put(house, 0);
        }
    }

    public static HousePointsState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, STORAGE_ID);
    }

    /** Sets a House's total and updates every player's display. Returns the stored total. */
    public static int set(MinecraftServer server, House house, int total) {
        HousePointsState state = get(server);
        int stored = state.store(house, total);
        WizardDataManager.markEveryoneDirty(server);
        return stored;
    }

    /** Adds to a House's total, or subtracts when negative. Returns the stored total. */
    public static int add(MinecraftServer server, House house, int amount) {
        long total = (long) get(server).total(house) + amount;
        return set(server, house, (int) MathHelper.clamp(total, 0L, MAX_POINTS));
    }

    public int total(House house) {
        return points.get(house);
    }

    public Map<House, Integer> totals() {
        return Collections.unmodifiableMap(points);
    }

    private int store(House house, int total) {
        int stored = MathHelper.clamp(total, 0, MAX_POINTS);
        points.put(house, stored);
        markDirty();
        return stored;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        points.forEach((house, total) -> nbt.putInt(house.asString(), total));
        return nbt;
    }

    private static HousePointsState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        HousePointsState state = new HousePointsState();
        for (House house : House.values()) {
            state.points.put(house, MathHelper.clamp(nbt.getInt(house.asString()), 0, MAX_POINTS));
        }
        return state;
    }
}
