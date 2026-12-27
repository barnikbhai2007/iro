package com.wizardingcraft.galeball;

import com.wizardingcraft.entity.galeball.CinderEntity;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SpellTimers;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.UpdateSelectedSlotS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Who has the Cinder, and how it changes hands. A player has it in their bag, a computer player in their hand. */
public final class Carrying {
    private static final int HOTBAR = PlayerInventory.getHotbarSize();

    /** The slot each player had in hand before the Cinder came. */
    private static final Map<UUID, Integer> SLOT_BEFORE = new HashMap<>();

    private Carrying() {
    }

    public static void registerLifecycle() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SLOT_BEFORE.clear());
        // However it gets out of a bag, the Cinder never lies about like any other thing. It stays a ball.
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity item && isCinder(item.getStack())) {
                // A tick later, because it has yet to be given its speed.
                SpellTimers.after(world, 1, () -> bringToLife(world, item));
            }
        });
    }

    private static void bringToLife(ServerWorld world, ItemEntity item) {
        if (!item.isRemoved()) {
            CinderEntity.release(world, item.getPos(), item.getVelocity().multiply(1.6), item.getStack(), item.getOwner());
            item.discard();
        }
    }

    public static boolean isCinder(ItemStack stack) {
        return stack.isOf(ModItems.CINDER);
    }

    public static boolean has(Entity entity) {
        if (entity instanceof PlayerEntity player) {
            return slotOf(player) >= 0;
        }
        return entity instanceof LivingEntity living && isCinder(living.getMainHandStack());
    }

    /** The Cinder that somebody has, or an empty stack. */
    public static ItemStack cinderOf(LivingEntity somebody) {
        if (somebody instanceof PlayerEntity player) {
            int slot = slotOf(player);
            return slot < 0 ? ItemStack.EMPTY : player.getInventory().getStack(slot);
        }
        ItemStack held = somebody.getMainHandStack();
        return isCinder(held) ? held : ItemStack.EMPTY;
    }

    private static int slotOf(PlayerEntity player) {
        PlayerInventory bag = player.getInventory();
        for (int slot = 0; slot < bag.size(); slot++) {
            if (isCinder(bag.getStack(slot))) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * Puts the Cinder into somebody's hand.
     *
     * @return whether they had room for it
     */
    public static boolean give(LivingEntity taker, ItemStack cinder) {
        if (taker instanceof ServerPlayerEntity player) {
            return giveToPlayer(player, cinder);
        }
        if (taker instanceof MobEntity mob && mob.getMainHandStack().isEmpty()) {
            mob.equipStack(EquipmentSlot.MAINHAND, cinder.copy());
            return true;
        }
        return false;
    }

    private static boolean giveToPlayer(ServerPlayerEntity player, ItemStack cinder) {
        if (has(player)) {
            return false;
        }
        PlayerInventory bag = player.getInventory();
        int before = bag.selectedSlot;
        int slot = bag.getMainHandStack().isEmpty() ? before : freeSlot(bag, 0, HOTBAR);
        if (slot < 0) {
            // No hand is free, so whatever is in it goes further down into the bag.
            int below = freeSlot(bag, HOTBAR, bag.main.size());
            if (below < 0) {
                return false;
            }
            bag.setStack(below, bag.getStack(before));
            slot = before;
        }
        bag.setStack(slot, cinder.copy());
        if (slot != before) {
            SLOT_BEFORE.put(player.getUuid(), before);
            select(player, slot);
        }
        return true;
    }

    private static int freeSlot(PlayerInventory bag, int from, int to) {
        for (int slot = from; slot < to; slot++) {
            if (bag.getStack(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    private static void select(ServerPlayerEntity player, int slot) {
        player.getInventory().selectedSlot = slot;
        player.networkHandler.sendPacket(new UpdateSelectedSlotS2CPacket(slot));
    }

    /** Takes the Cinder away from somebody. Empty if they do not have it. */
    public static ItemStack takeFrom(LivingEntity carrier) {
        if (carrier instanceof PlayerEntity player) {
            int slot = slotOf(player);
            if (slot < 0) {
                return ItemStack.EMPTY;
            }
            player.clearActiveItem();
            ItemStack stack = player.getInventory().removeStack(slot);
            Integer before = SLOT_BEFORE.remove(player.getUuid());
            if (before != null && player instanceof ServerPlayerEntity rider && player.getInventory().selectedSlot == slot) {
                select(rider, before);
            }
            return stack;
        }
        ItemStack held = carrier.getMainHandStack();
        if (!isCinder(held)) {
            return ItemStack.EMPTY;
        }
        carrier.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        return held;
    }

    /** Lets the Cinder go with a certain speed. Null if this one does not have it. */
    public static @Nullable CinderEntity release(LivingEntity carrier, Vec3d from, Vec3d velocity) {
        ItemStack cinder = takeFrom(carrier);
        return cinder.isEmpty() ? null : CinderEntity.release((ServerWorld) carrier.getWorld(), from, velocity, cinder, carrier);
    }

    /** Somebody was hit so hard that they lost hold of it. */
    public static @Nullable CinderEntity knockLoose(LivingEntity carrier, Vec3d push) {
        Vec3d stray = new Vec3d(carrier.getRandom().nextTriangular(0.0, 0.2), 0.35, carrier.getRandom().nextTriangular(0.0, 0.2));
        return release(carrier, carrier.getPos().add(0.0, carrier.getHeight() * 0.6, 0.0), push.multiply(0.5).add(stray));
    }
}
