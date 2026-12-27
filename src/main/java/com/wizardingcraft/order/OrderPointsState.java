package com.wizardingcraft.order;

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

/** World-wide Order points, saved with the overworld. */
public final class OrderPointsState extends PersistentState {
    public static final int MAX_POINTS = 999_999;

    private static final String STORAGE_ID = WizardingCraft.MOD_ID + "_order_points";
    private static final Type<OrderPointsState> TYPE =
            new Type<>(OrderPointsState::new, OrderPointsState::fromNbt, null);

    private final Map<MagicOrder, Integer> points = new EnumMap<>(MagicOrder.class);

    public OrderPointsState() {
        for (MagicOrder order : MagicOrder.values()) {
            points.put(order, 0);
        }
    }

    public static OrderPointsState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, STORAGE_ID);
    }

    /** Sets an Order's total and updates every player's display. Returns the stored total. */
    public static int set(MinecraftServer server, MagicOrder order, int total) {
        OrderPointsState state = get(server);
        int stored = state.store(order, total);
        WizardDataManager.markEveryoneDirty(server);
        return stored;
    }

    /** Adds to an Order's total, or subtracts when negative. Returns the stored total. */
    public static int add(MinecraftServer server, MagicOrder order, int amount) {
        long total = (long) get(server).total(order) + amount;
        return set(server, order, (int) MathHelper.clamp(total, 0L, MAX_POINTS));
    }

    public int total(MagicOrder order) {
        return points.get(order);
    }

    public Map<MagicOrder, Integer> totals() {
        return Collections.unmodifiableMap(points);
    }

    private int store(MagicOrder order, int total) {
        int stored = MathHelper.clamp(total, 0, MAX_POINTS);
        points.put(order, stored);
        markDirty();
        return stored;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        points.forEach((order, total) -> nbt.putInt(order.asString(), total));
        return nbt;
    }

    private static OrderPointsState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        OrderPointsState state = new OrderPointsState();
        for (MagicOrder order : MagicOrder.values()) {
            state.points.put(order, MathHelper.clamp(nbt.getInt(order.asString()), 0, MAX_POINTS));
        }
        return state;
    }
}
