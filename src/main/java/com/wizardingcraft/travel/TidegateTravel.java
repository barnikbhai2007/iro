package com.wizardingcraft.travel;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.block.TidegateVeilBlock;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import com.wizardingcraft.world.SkerryRealm;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;
import net.minecraft.world.TeleportTarget;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

/** Opens Tidegates and takes people through them. Everybody comes back where they left. */
public final class TidegateTravel extends PersistentState {
    private static final String STORAGE_ID = WizardingCraft.MOD_ID + "_tidegates";
    private static final Type<TidegateTravel> TYPE = new Type<>(TidegateTravel::new, TidegateTravel::fromNbt, null);
    /** Larger openings than this are no gate. */
    private static final int WIDEST = 48;
    private static final int SEA = 0x4AE3CC;
    private static final int FOAM = 0xE6FFFA;

    private final Map<UUID, GlobalPos> shores = new HashMap<>();

    private static TidegateTravel get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, STORAGE_ID);
    }

    /**
     * Fills the opening beside a stone with the veil, if stones close it all around.
     *
     * @param side the side of the stone that was touched, which is tried first
     */
    public static boolean open(ServerWorld world, BlockPos stone, Direction side) {
        if (openBeside(world, stone.offset(side))) {
            return true;
        }
        for (Direction other : Direction.values()) {
            if (other != side && openBeside(world, stone.offset(other))) {
                return true;
            }
        }
        return false;
    }

    private static boolean openBeside(ServerWorld world, BlockPos start) {
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            Set<BlockPos> opening = measure(world, start, axis);
            if (!opening.isEmpty()) {
                BlockState veil = ModBlocks.TIDEGATE_VEIL.getDefaultState().with(TidegateVeilBlock.AXIS, axis);
                Vec3d middle = Vec3d.ZERO;
                for (BlockPos pos : opening) {
                    // First without a word to the neighbours, or the first pieces would fall back out.
                    world.setBlockState(pos, veil, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                    middle = middle.add(Vec3d.ofCenter(pos).multiply(1.0 / opening.size()));
                }
                opening.forEach(pos -> world.updateNeighbors(pos, veil.getBlock()));
                opening.forEach(pos -> veil.updateNeighbors(world, pos, Block.NOTIFY_ALL));
                announce(world, middle);
                return true;
            }
        }
        return false;
    }

    private static Set<BlockPos> measure(ServerWorld world, BlockPos start, Direction.Axis axis) {
        Direction along = Direction.from(axis, Direction.AxisDirection.POSITIVE);
        Set<BlockPos> opening = new HashSet<>();
        Queue<BlockPos> next = new ArrayDeque<>();
        next.add(start);
        while (!next.isEmpty()) {
            BlockPos pos = next.remove();
            BlockState state = world.getBlockState(pos);
            if (state.isOf(ModBlocks.TIDEGATE_STONE) || opening.contains(pos)) {
                continue;
            }
            if (!state.isAir() && !state.isReplaceable() || opening.size() >= WIDEST) {
                return Set.of();
            }
            opening.add(pos);
            next.add(pos.up());
            next.add(pos.down());
            next.add(pos.offset(along));
            next.add(pos.offset(along.getOpposite()));
        }
        return opening;
    }

    private static void announce(ServerWorld world, Vec3d middle) {
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, middle).colors(SEA, FOAM).intensity(1.8F).ticks(20).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHOCKWAVE, middle.add(0.0, -1.5, 0.0)).colors(SEA, FOAM).intensity(4.0F).ticks(18).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.LIGHT, middle).intensity(1.0F).ticks(40).build());
        SoundMix.of(SoundEvents.BLOCK_CONDUIT_ACTIVATE, 1.5F, 0.8F).and(SoundEvents.BLOCK_BELL_RESONATE, 1.0F, 1.3F)
                .and(SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1.0F, 0.7F).playAt(world, middle);
    }

    /** Where somebody comes out who steps into a veil. */
    public static @Nullable TeleportTarget across(ServerWorld from, Entity traveller) {
        return from.getRegistryKey().equals(SkerryRealm.WORLD) ? home(from.getServer(), traveller) : away(from, traveller, SkerryRealm.Place.MARKET);
    }

    /** Takes a player to a place of the Skerry, and remembers where they came from. */
    public static boolean sail(ServerPlayerEntity player, SkerryRealm.Place place) {
        TeleportTarget target = away(player.getServerWorld(), player, place);
        if (target == null) {
            return false;
        }
        player.stopRiding();
        player.teleportTo(target);
        return true;
    }

    public static void sailHome(ServerPlayerEntity player) {
        player.stopRiding();
        player.teleportTo(home(player.server, player));
    }

    private static @Nullable TeleportTarget away(ServerWorld from, Entity traveller, SkerryRealm.Place place) {
        ServerWorld skerry = from.getServer().getWorld(SkerryRealm.WORLD);
        if (skerry == null) {
            return null;
        }
        if (from != skerry) {
            TidegateTravel travel = get(from.getServer());
            travel.shores.put(traveller.getUuid(), GlobalPos.create(from.getRegistryKey(), traveller.getBlockPos()));
            travel.markDirty();
        }
        return target(skerry, place.pos(), place.yaw(), 0.0F);
    }

    private static TeleportTarget home(MinecraftServer server, Entity traveller) {
        GlobalPos shore = get(server).shores.get(traveller.getUuid());
        ServerWorld home = shore == null ? null : server.getWorld(shore.dimension());
        if (home == null) {
            ServerWorld overworld = server.getOverworld();
            return target(overworld, Vec3d.ofBottomCenter(overworld.getSpawnPos()), overworld.getSpawnAngle(), 0.0F);
        }
        return target(home, Vec3d.ofBottomCenter(shore.pos()), traveller.getYaw(), traveller.getPitch());
    }

    private static TeleportTarget target(ServerWorld world, Vec3d pos, float yaw, float pitch) {
        return new TeleportTarget(world, pos, Vec3d.ZERO, yaw, pitch, TeleportTarget.ADD_PORTAL_CHUNK_TICKET.then(traveller ->
                SoundMix.of(SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.8F, 0.8F).and(SoundEvents.BLOCK_BELL_RESONATE, 0.8F, 1.2F).playOn(traveller)));
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        shores.forEach((who, shore) -> GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, shore).result().ifPresent(pos -> nbt.put(who.toString(), pos)));
        return nbt;
    }

    private static TidegateTravel fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        TidegateTravel travel = new TidegateTravel();
        for (String who : nbt.getKeys()) {
            NbtElement shore = nbt.get(who);
            GlobalPos.CODEC.parse(NbtOps.INSTANCE, shore).resultOrPartial(WizardingCraft.LOGGER::warn)
                    .ifPresent(pos -> travel.shores.put(UUID.fromString(who), pos));
        }
        return travel;
    }
}
