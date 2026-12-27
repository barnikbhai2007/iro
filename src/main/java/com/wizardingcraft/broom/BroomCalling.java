package com.wizardingcraft.broom;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.item.BroomItem;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.spell.SpellTimers;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Whistling for a broom. The one somebody rode last comes to them from wherever it is. */
public final class BroomCalling {
    /** Within this many blocks the broom itself comes flying. From further away it arrives out of the sky. */
    private static final double IN_SIGHT = 96.0;
    private static final double ARRIVES_FROM = 26.0;
    private static final double ARRIVES_ABOVE = 13.0;
    private static final int REST_TICKS = 15;

    /** When each player may whistle again. */
    private static final Map<UUID, Integer> RESTING = new HashMap<>();

    private BroomCalling() {
    }

    public static void registerLifecycle() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> RESTING.clear());
    }

    /** From now on this broom answers this player. */
    static void bind(ServerPlayerEntity rider, BroomEntity broom) {
        WizardDataManager.update(rider, data -> data.withBoundBroom(Optional.of(broom.getUuid())));
        BroomLedger.get(rider.server).out(broom);
    }

    /** The player whistled. */
    public static void whistle(ServerPlayerEntity player) {
        int now = player.server.getTicks();
        if (player.isSpectator() || player.hasVehicle() || RESTING.getOrDefault(player.getUuid(), 0) > now) {
            return;
        }
        RESTING.put(player.getUuid(), now + REST_TICKS);
        if (call(player) != null) {
            play(player, 1.33F);
            SpellTimers.after(player.getServerWorld(), 3, () -> play(player, 1.78F));
        } else {
            play(player, 0.75F);
            player.sendMessage(Text.translatable("message.wizardingcraft.broom.none").formatted(Formatting.GRAY), true);
        }
    }

    private static void play(ServerPlayerEntity player, float pitch) {
        player.getWorld().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.BLOCK_NOTE_BLOCK_FLUTE.value(), SoundCategory.PLAYERS, 1.4F, pitch);
    }

    /**
     * Sends a player's broom to them.
     *
     * @return the one that is on its way, if there is any
     */
    public static @Nullable BroomEntity call(ServerPlayerEntity player) {
        if (player.hasVehicle()) {
            return null;
        }
        BroomEntity broom = find(player);
        if (broom != null) {
            broom.setErrand(new BroomErrand(broom, player));
        }
        return broom;
    }

    /** A player's own broom, brought into their world from wherever it is, or out of their bag. */
    public static @Nullable BroomEntity find(ServerPlayerEntity player) {
        Optional<UUID> bound = WizardDataManager.get(player).boundBroom();
        BroomEntity broom = bound.map(id -> fetch(player, id)).orElse(null);
        return broom != null ? broom : takeFromBag(player, bound);
    }

    /** The broom itself if it is near, or else the same broom made anew somewhere in the sky ahead. */
    private static @Nullable BroomEntity fetch(ServerPlayerEntity player, UUID id) {
        for (ServerWorld world : player.server.getWorlds()) {
            if (world.getEntity(id) instanceof BroomEntity broom && !broom.isRemoved()) {
                if (broom.hasPassengers()) {
                    return null;
                }
                if (world == player.getWorld() && broom.squaredDistanceTo(player) < IN_SIGHT * IN_SIGHT && world.shouldTickEntity(broom.getBlockPos())) {
                    return broom;
                }
            }
        }
        BroomLedger ledger = BroomLedger.get(player.server);
        BroomLedger.Entry entry = ledger.whereabouts(id).orElse(null);
        if (entry == null) {
            return null;
        }
        ledger.recall(id);
        for (ServerWorld world : player.server.getWorlds()) {
            if (world.getEntity(id) instanceof BroomEntity left) {
                left.discard();
            }
        }
        BroomEntity broom = new BroomEntity(ModEntities.BROOM, player.getServerWorld());
        broom.setUuid(id);
        broom.setKind(entry.kind());
        broom.setCustomName(entry.name().orElse(null));
        broom.setCalls(ledger.calls(id));
        return arrive(player, broom);
    }

    /** Puts a new broom into the sky ahead of a player, or right beside them if they are not under the sky. */
    public static BroomEntity arrive(ServerPlayerEntity player, BroomEntity broom) {
        boolean underSky = player.getWorld().isSkyVisible(BlockPos.ofFloored(player.getEyePos()));
        float side = player.getRandom().nextBoolean() ? 28.0F : -28.0F;
        Vec3d from = player.getPos().add(Vec3d.fromPolar(0.0F, player.getYaw() + side).multiply(underSky ? ARRIVES_FROM : 4.0))
                .add(0.0, underSky ? ARRIVES_ABOVE : 0.5, 0.0);
        broom.refreshPositionAndAngles(from.x, from.y, from.z, player.getYaw() + side + 180.0F, 20.0F);
        player.getServerWorld().spawnEntity(broom);
        if (!broom.isLoaned()) {
            BroomLedger.get(player.server).out(broom);
        }
        return broom;
    }

    /** The broom a player rode last, or else any other they carry. */
    private static @Nullable BroomEntity takeFromBag(ServerPlayerEntity player, Optional<UUID> bound) {
        PlayerInventory bag = player.getInventory();
        int found = -1;
        for (int slot = 0; slot < bag.size(); slot++) {
            ItemStack stack = bag.getStack(slot);
            if (stack.getItem() instanceof BroomItem) {
                boolean isBound = bound.isPresent() && bound.get().equals(stack.get(ModComponents.BROOM_ID));
                if (found < 0 || isBound) {
                    found = slot;
                }
                if (isBound) {
                    break;
                }
            }
        }
        if (found < 0) {
            return null;
        }
        ItemStack stack = bag.getStack(found);
        BroomEntity broom = BroomItem.release(player.getServerWorld(), stack, player.getPos().add(0.0, 0.6, 0.0), player.getYaw());
        stack.decrementUnlessCreative(1, player);
        return broom;
    }
}
