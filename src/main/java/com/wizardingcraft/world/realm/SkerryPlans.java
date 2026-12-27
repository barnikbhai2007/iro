package com.wizardingcraft.world.realm;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.world.FieldPlan;
import com.wizardingcraft.world.SkerryRealm;
import com.wizardingcraft.world.academy.AcademyPlan;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.market.WickmarketPlan;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.block.BlockState;
import net.minecraft.block.PlantBlock;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Everything that has been built in the Skerry, sorted by chunk, so that each chunk can be filled by itself. */
public final class SkerryPlans {
    record Placed(BlockPos pos, BlockState state) {
    }

    record Chest(BlockPos pos, RegistryKey<LootTable> loot) {
    }

    /** What belongs to one chunk. */
    static final class Part {
        final List<Placed> blocks = new ArrayList<>();
        final List<Chest> chests = new ArrayList<>();
        final List<Blueprint.Resident> residents = new ArrayList<>();
    }

    /** Drawn once, when the first chunk asks for it. */
    private static final class Drawn {
        private static final Long2ObjectMap<Part> PARTS = draw();
    }

    private SkerryPlans() {
    }

    static @Nullable Part in(ChunkPos chunk) {
        return Drawn.PARTS.get(chunk.toLong());
    }

    /** Starts drawing in the background, so that the first traveller does not have to wait for it. */
    public static void prepare() {
        Util.getMainWorkerExecutor().execute(() -> WizardingCraft.LOGGER.debug("The Skerry is drawn: {} chunks", Drawn.PARTS.size()));
    }

    private static Long2ObjectMap<Part> draw() {
        Long2ObjectMap<Part> parts = new Long2ObjectOpenHashMap<>();
        LongSet taken = new LongOpenHashSet();
        sort(parts, taken, WildsPlan.draw(), BlockPos.ORIGIN, BlockRotation.NONE);
        sort(parts, taken, FieldPlan.draw(), SkerryRealm.FIELD.center(), SkerryRealm.FIELD.turn());
        sort(parts, taken, WickmarketPlan.draw(true), SkerryRealm.MARKET, BlockRotation.NONE);
        sort(parts, taken, AcademyPlan.draw(), SkerryRealm.ACADEMY, BlockRotation.NONE);
        return parts;
    }

    private static void sort(Long2ObjectMap<Part> parts, LongSet taken, Blueprint plan, BlockPos origin, BlockRotation turn) {
        plan.eachFooting((place, state) -> {
            BlockPos top = place.rotate(turn).add(origin);
            BlockState turned = state.rotate(turn);
            for (int y = top.getY(); y > SkerryTerrain.top(top.getX(), top.getZ()); y--) {
                BlockPos pos = new BlockPos(top.getX(), y, top.getZ());
                part(parts, pos).blocks.add(new Placed(pos, turned));
            }
        });
        plan.eachBlock((place, state) -> {
            BlockPos pos = place.rotate(turn).add(origin);
            // Where a bridge of one plan ends on the rock of another, no grass grows through it.
            if (taken.add(pos.asLong()) || !(state.getBlock() instanceof PlantBlock)) {
                part(parts, pos).blocks.add(new Placed(pos, state.rotate(turn)));
            }
        });
        plan.eachChest((place, loot) -> {
            BlockPos pos = place.rotate(turn).add(origin);
            part(parts, pos).chests.add(new Chest(pos, loot));
        });
        plan.residents(origin, turn).forEach(resident -> part(parts, BlockPos.ofFloored(resident.place().add(0.5, 0.0, 0.5))).residents.add(resident));
    }

    private static Part part(Long2ObjectMap<Part> parts, BlockPos pos) {
        return parts.computeIfAbsent(ChunkPos.toLong(pos), key -> new Part());
    }
}
