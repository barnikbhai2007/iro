package com.wizardingcraft.galeball;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.world.FieldPlan;
import com.wizardingcraft.world.build.Constructions;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.PersistentState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Every Galeball field in a world, saved with it. */
public final class GaleballFields extends PersistentState {
    private static final String STORAGE_ID = WizardingCraft.MOD_ID + "_galeball_fields";
    private static final String FIELDS = "Fields";
    private static final Type<GaleballFields> TYPE = new Type<>(GaleballFields::new, GaleballFields::fromNbt, null);

    /** How long a field takes to rise out of the ground, in ticks. */
    private static final int RISING_TICKS = 70;
    private static final int SAMPLE_GAP = 8;

    private final List<GaleballField> fields = new ArrayList<>();

    public static GaleballFields get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(TYPE, STORAGE_ID);
    }

    /** The field whose middle is closest to a place, if one is within reach. */
    public Optional<GaleballField> nearest(Vec3d pos, double reach) {
        return fields.stream()
                .filter(field -> field.center().getSquaredDistance(pos) <= reach * reach)
                .min(Comparator.comparingDouble(field -> field.center().getSquaredDistance(pos)));
    }

    public List<GaleballField> all() {
        return Collections.unmodifiableList(fields);
    }

    /** Makes sure that a field which is part of the land is known. */
    public void keep(GaleballField field) {
        if (!fields.contains(field)) {
            remember(field);
        }
    }

    private void remember(GaleballField field) {
        // A new field takes the place of any that it was built over.
        fields.removeIf(old -> old.surroundings().intersects(field.surroundings()));
        fields.add(field);
        markDirty();
    }

    /**
     * Builds a field in front of somebody, with its long side to them. They end up at the way in.
     *
     * @param whenDone runs once it stands
     */
    public static GaleballField raise(ServerWorld world, BlockPos from, Direction towards, Runnable whenDone) {
        int distance = FieldPlan.REACH_ACROSS - 6;
        BlockPos middle = from.offset(towards, distance);
        Direction.Axis axis = towards.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        GaleballField field = new GaleballField(new BlockPos(middle.getX(), levelOf(world, middle, axis), middle.getZ()), axis);
        get(world).remember(field);
        Constructions.begin(world, FieldPlan.draw(), field.center(), field.turn(), RISING_TICKS,
                (share, layer) -> rumble(world, field, share, layer), () -> {
                    freeWhoeverIsStuck(world, field);
                    chime(world, field);
                    whenDone.run();
                });
        return field;
    }

    /** The height that most of the ground has, so that as little as possible has to be dug up or filled in. */
    private static int levelOf(ServerWorld world, BlockPos middle, Direction.Axis axis) {
        int alongX = axis == Direction.Axis.X ? FieldPlan.REACH_ALONG : FieldPlan.REACH_ACROSS;
        int alongZ = axis == Direction.Axis.X ? FieldPlan.REACH_ACROSS : FieldPlan.REACH_ALONG;
        List<Integer> heights = new ArrayList<>();
        for (int x = -alongX; x <= alongX; x += SAMPLE_GAP) {
            for (int z = -alongZ; z <= alongZ; z += SAMPLE_GAP) {
                BlockPos spot = middle.add(x, 0, z);
                world.getChunk(spot);
                heights.add(world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, spot.getX(), spot.getZ()));
            }
        }
        Collections.sort(heights);
        return heights.get(heights.size() / 2);
    }

    /** Stone and timber falling into place, higher and higher. */
    private static void rumble(ServerWorld world, GaleballField field, float share, int layer) {
        if (world.getServer().getTicks() % 3 != 0) {
            return;
        }
        double side = world.random.nextBoolean() ? 1.0 : -1.0;
        Vec3d spot = field.at((world.random.nextDouble() - 0.5) * 90.0, layer - field.center().getY(), side * 24.0);
        SoundMix.of(SoundEvents.BLOCK_DEEPSLATE_BRICKS_PLACE, 3.0F, 0.6F + 0.6F * share)
                .and(SoundEvents.BLOCK_WOOD_PLACE, 3.0F, 0.6F + 0.7F * share)
                .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 2.5F, 0.6F + share)
                .playAt(world, spot);
    }

    private static void chime(ServerWorld world, GaleballField field) {
        SoundMix.of(SoundEvents.BLOCK_BELL_USE, 6.0F, 0.75F)
                .and(SoundEvents.BLOCK_BELL_RESONATE, 4.0F, 1.2F)
                .and(SoundEvents.BLOCK_BEACON_ACTIVATE, 5.0F, 1.2F)
                .playAt(world, field.at(0.0, 4.0, 0.0));
    }

    private static void freeWhoeverIsStuck(ServerWorld world, GaleballField field) {
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, field.surroundings(), player -> !player.isSpectator())) {
            BlockPos feet = player.getBlockPos();
            BlockState at = world.getBlockState(feet);
            if (at.shouldSuffocate(world, feet) || !world.isSpaceEmpty(player)) {
                player.requestTeleport(player.getX(), world.getTopY(Heightmap.Type.MOTION_BLOCKING, feet.getX(), feet.getZ()), player.getZ());
            }
        }
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        GaleballField.CODEC.listOf().encodeStart(NbtOps.INSTANCE, fields).result().ifPresent(list -> nbt.put(FIELDS, list));
        return nbt;
    }

    private static GaleballFields fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        GaleballFields state = new GaleballFields();
        NbtElement list = nbt.get(FIELDS);
        if (list != null) {
            GaleballField.CODEC.listOf().parse(NbtOps.INSTANCE, list).resultOrPartial(WizardingCraft.LOGGER::warn).ifPresent(state.fields::addAll);
        }
        return state;
    }
}
