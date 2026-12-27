package com.wizardingcraft.client.screen;

import com.wizardingcraft.network.payload.OpenTravelChartPayload;
import com.wizardingcraft.network.payload.OpenTravelChartPayload.Stop;
import com.wizardingcraft.network.payload.TidewellTravelPayload;
import com.wizardingcraft.registry.ModItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.Comparator;
import java.util.List;

/** The parchment that floats up out of a lit tidewell, with all the wells one can go to. */
public final class TravelChartScreen extends ParchmentListScreen<Stop> {
    private static final String[] WINDS = {"s", "sw", "w", "nw", "n", "ne", "e", "se"};

    private final OpenTravelChartPayload chart;

    public TravelChartScreen(OpenTravelChartPayload chart) {
        super(Text.translatable("travel.wizardingcraft.title"));
        this.chart = chart;
    }

    /** Those in this world by their distance, then all others. */
    @Override
    protected List<Stop> entries() {
        if (client == null || client.player == null) {
            return chart.stops();
        }
        BlockPos here = client.player.getBlockPos();
        return chart.stops().stream().sorted(Comparator.comparingDouble(stop -> isInThisWorld(stop) ? stop.pool().getSquaredDistance(here) : Double.MAX_VALUE)).toList();
    }

    /** The well that somebody stands in front of is always on the chart. */
    @Override
    protected boolean isEmpty() {
        return chart.stops().size() < 2;
    }

    @Override
    protected Text emptyText() {
        return Text.translatable("travel.wizardingcraft.alone");
    }

    @Override
    protected Text label(Stop stop) {
        return stop.displayName();
    }

    /** Where a well lies, seen from here. */
    @Override
    protected Text note(Stop stop) {
        if (stop.id().equals(chart.here())) {
            return Text.translatable("travel.wizardingcraft.here");
        }
        if (client == null || client.player == null || !isInThisWorld(stop)) {
            return Text.translatableWithFallback("dimension." + stop.world().toTranslationKey(), stop.world().getPath().replace('_', ' '));
        }
        double x = stop.pool().getX() + 0.5 - client.player.getX();
        double z = stop.pool().getZ() + 0.5 - client.player.getZ();
        int wind = Math.floorMod(Math.round((float) Math.toDegrees(Math.atan2(-x, z)) / 45.0F), WINDS.length);
        return Text.translatable("travel.wizardingcraft.away", Math.round((float) Math.hypot(x, z)), Text.translatable("travel.wizardingcraft.wind." + WINDS[wind]));
    }

    private boolean isInThisWorld(Stop stop) {
        return client != null && client.world != null && client.world.getRegistryKey().getValue().equals(stop.world());
    }

    @Override
    protected boolean canChoose(Stop stop) {
        return !stop.id().equals(chart.here());
    }

    @Override
    protected void choose(Stop stop) {
        play(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.0F, 1.3F);
        ClientPlayNetworking.send(new TidewellTravelPayload(stop.id()));
    }

    @Override
    protected ItemStack ornament() {
        return new ItemStack(ModItems.MOONSALT);
    }
}
