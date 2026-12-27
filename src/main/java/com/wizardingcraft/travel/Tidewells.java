package com.wizardingcraft.travel;

import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Finds the entry that belongs to a basin, or writes one the first time somebody needs it. */
public final class Tidewells {
    /** What wells out in the world are called until somebody gives them a better name. */
    private static final List<String> NAMES = List.of("Gull's Rest", "Silver Shallows", "Widow's Lantern", "Low Ebb", "Barnacle Steps", "The Quiet Pool",
            "Cormorant Perch", "Moonrise Landing", "Samphire Hollow", "Far Mooring", "Kelp and Candle", "Old Slipway", "Whale's Ear", "Ninth Wave",
            "Saltglass", "Heron Watch", "Netmender's Corner", "The Lee", "Amber Cove", "Puffin's Doorstep", "Slack Water", "Beacon End", "Driftwood Rest", "Tern Rock");

    private Tidewells() {
    }

    public static Tidewell at(ServerWorld world, BlockPos pool) {
        TidewellNetwork network = TidewellNetwork.get(world.getServer());
        return network.findAt(world.getRegistryKey(), pool).orElseGet(() -> {
            Tidewell found = found(world, pool.toImmutable(), network);
            network.put(found);
            return found;
        });
    }

    /** Puts the basins of the Skerry on the list, so that they can be reached before anybody has seen them. */
    public static void writeDownSkerry(MinecraftServer server) {
        TidewellNetwork network = TidewellNetwork.get(server);
        for (SkerryWell place : SkerryWell.values()) {
            Tidewell entry = place.entry();
            Tidewell known = network.find(place.id()).orElse(null);
            if (known == null || !known.pool().equals(entry.pool())) {
                network.put(entry);
            }
        }
    }

    public static void rename(ServerWorld world, BlockPos pool, String name) {
        Tidewell well = at(world, pool);
        TidewellNetwork.get(world.getServer()).put(new Tidewell(well.id(), name, well.dimension(), well.pool(), well.arrival(), well.facing()));
    }

    private static Tidewell found(ServerWorld world, BlockPos pool, TidewellNetwork network) {
        BlockPos arrival = pool.up();
        float facing = 0.0F;
        for (Direction side : new Direction[]{Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.WEST}) {
            BlockPos beside = pool.offset(side);
            if (isFree(world, beside) && isFree(world, beside.up()) && !isFree(world, beside.down())) {
                arrival = beside;
                facing = side.asRotation();
                break;
            }
        }
        return new Tidewell(UUID.randomUUID(), nameFor(pool, network), world.getRegistryKey(), pool, arrival, facing);
    }

    private static boolean isFree(ServerWorld world, BlockPos pos) {
        return world.getBlockState(pos).getCollisionShape(world, pos).isEmpty();
    }

    private static String nameFor(BlockPos pool, TidewellNetwork network) {
        Set<String> taken = network.all().stream().map(Tidewell::name).collect(Collectors.toSet());
        int first = Math.floorMod((int) HashCommon.mix(pool.asLong()), NAMES.size());
        for (int i = 0; i < NAMES.size(); i++) {
            String name = NAMES.get((first + i) % NAMES.size());
            if (!taken.contains(name)) {
                return name;
            }
        }
        return NAMES.get(first) + " " + (taken.size() + 1);
    }
}
