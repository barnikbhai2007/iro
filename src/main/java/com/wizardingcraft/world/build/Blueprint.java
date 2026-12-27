package com.wizardingcraft.world.build;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * A building on paper. Places are counted from the building's own middle: x to the right, y up from the first layer
 * above the ground, z to the back. Whatever is drawn later covers what was there before.
 */
public final class Blueprint {
    private final Long2ObjectLinkedOpenHashMap<BlockState> blocks = new Long2ObjectLinkedOpenHashMap<>();
    private final Long2ObjectLinkedOpenHashMap<BlockState> footings = new Long2ObjectLinkedOpenHashMap<>();
    private final List<BlockBox> cleared = new ArrayList<>();
    private final Long2ObjectLinkedOpenHashMap<RegistryKey<LootTable>> chests = new Long2ObjectLinkedOpenHashMap<>();
    private final List<Resident> residents = new ArrayList<>();

    /** Makes whoever lives somewhere. */
    @FunctionalInterface
    public interface Arrival {
        /**
         * @param place the middle of the feet
         * @param yaw   where they look
         */
        @Nullable Entity in(World world, Vec3d place, float yaw);
    }

    /**
     * Someone who belongs to the building.
     *
     * @param place counted like the blocks, so that whole numbers are the middles of blocks
     * @param yaw   where they look, 180 being the front of the plan
     */
    public record Resident(Vec3d place, float yaw, Arrival arrival) {
        Resident turned(int x, int y, int z, BlockRotation turn) {
            Vec3d at = switch (turn) {
                case NONE -> place;
                case CLOCKWISE_90 -> new Vec3d(-place.z, place.y, place.x);
                case CLOCKWISE_180 -> new Vec3d(-place.x, place.y, -place.z);
                case COUNTERCLOCKWISE_90 -> new Vec3d(place.z, place.y, -place.x);
            };
            float turned = yaw + 90.0F * turn.ordinal();
            return new Resident(at.add(x, y, z), turned, arrival);
        }

        /** Lets them move in, unless they cannot live in this world. */
        public void moveIn(ServerWorldAccess world) {
            Vec3d feet = place.add(0.5, 0.0, 0.5);
            Entity entity = arrival.in(world.toServerWorld(), feet, yaw);
            if (entity == null) {
                return;
            }
            // Things on a wall know their place from the start.
            if (!(entity instanceof AbstractDecorationEntity)) {
                entity.refreshPositionAndAngles(feet.x, feet.y, feet.z, yaw, 0.0F);
                entity.setHeadYaw(yaw);
                entity.setBodyYaw(yaw);
            }
            world.spawnEntity(entity);
        }
    }

    public Blueprint set(int x, int y, int z, BlockState state) {
        blocks.put(BlockPos.asLong(x, y, z), state);
        return this;
    }

    public Blueprint set(int x, int y, int z, Block block) {
        return set(x, y, z, block.getDefaultState());
    }

    /** Fills a box. The corners may be given in any order. */
    public Blueprint fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
            for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    set(x, y, z, state);
                }
            }
        }
        return this;
    }

    public Blueprint fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        return fill(x0, y0, z0, x1, y1, z1, block.getDefaultState());
    }

    /** Takes back what was drawn here, so that this place stays the way the world has it. */
    public Blueprint erase(int x, int y, int z) {
        blocks.remove(BlockPos.asLong(x, y, z));
        return this;
    }

    /** What is drawn here so far, if anything. */
    public @Nullable BlockState at(int x, int y, int z) {
        return blocks.get(BlockPos.asLong(x, y, z));
    }

    /** Empties a box of whatever the world has there, before anything is built. */
    public Blueprint clear(int x0, int y0, int z0, int x1, int y1, int z1) {
        cleared.add(BlockBox.create(new BlockPos(x0, y0, z0), new BlockPos(x1, y1, z1)));
        return this;
    }

    /** Carries this column down from the given height until it stands on solid ground. */
    public Blueprint footing(int x, int y, int z, BlockState state) {
        footings.put(BlockPos.asLong(x, y, z), state);
        return this;
    }

    /** Puts down a chest. What is in it is only decided when somebody opens it. */
    public Blueprint chest(int x, int y, int z, Direction front, RegistryKey<LootTable> loot) {
        chests.put(BlockPos.asLong(x, y, z), loot);
        return set(x, y, z, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, front));
    }

    /** Gives somebody a home here. */
    public Blueprint resident(double x, double y, double z, float yaw, Arrival arrival) {
        residents.add(new Resident(new Vec3d(x, y, z), yaw, arrival));
        return this;
    }

    /** Gives a creature a home here. */
    public Blueprint resident(double x, double y, double z, float yaw, EntityType<?> type) {
        return resident(x, y, z, yaw, (world, place, facing) -> type.create(world));
    }

    /** Copies another plan into this one, turned about its own middle. */
    public Blueprint stamp(Blueprint part, int x, int y, int z, BlockRotation turn) {
        part.blocks.forEach((place, state) -> {
            BlockPos at = BlockPos.fromLong(place).rotate(turn);
            set(at.getX() + x, at.getY() + y, at.getZ() + z, state.rotate(turn));
        });
        part.footings.forEach((place, state) -> {
            BlockPos at = BlockPos.fromLong(place).rotate(turn);
            footing(at.getX() + x, at.getY() + y, at.getZ() + z, state.rotate(turn));
        });
        part.chests.forEach((place, loot) -> chests.put(BlockPos.fromLong(place).rotate(turn).add(x, y, z).asLong(), loot));
        part.residents.forEach(resident -> residents.add(resident.turned(x, y, z, turn)));
        for (BlockBox box : part.cleared) {
            BlockPos low = new BlockPos(box.getMinX(), box.getMinY(), box.getMinZ()).rotate(turn);
            BlockPos high = new BlockPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()).rotate(turn);
            cleared.add(BlockBox.create(low.add(x, y, z), high.add(x, y, z)));
        }
        return this;
    }

    public int size() {
        return blocks.size();
    }

    List<BlockBox> cleared() {
        return Collections.unmodifiableList(cleared);
    }

    /** Those who live here once the plan's middle stands at an origin in the world. */
    public List<Resident> residents(BlockPos origin, BlockRotation turn) {
        return residents.stream().map(resident -> resident.turned(origin.getX(), origin.getY(), origin.getZ(), turn)).toList();
    }

    public void eachChest(BiConsumer<BlockPos, RegistryKey<LootTable>> action) {
        chests.forEach((place, loot) -> action.accept(BlockPos.fromLong(place), loot));
    }

    public void eachBlock(BiConsumer<BlockPos, BlockState> action) {
        blocks.forEach((place, state) -> action.accept(BlockPos.fromLong(place), state));
    }

    public void eachFooting(BiConsumer<BlockPos, BlockState> action) {
        footings.forEach((place, state) -> action.accept(BlockPos.fromLong(place), state));
    }
}
