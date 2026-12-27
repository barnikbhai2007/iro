package com.wizardingcraft.showcase;

import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.house.House;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import com.wizardingcraft.travel.SkerryWell;
import net.minecraft.component.EnchantmentEffectComponentTypes;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.UpdateSelectedSlotS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.StringIdentifiable;

import java.util.List;

/** Everything somebody needs for a shot, ready in the hotbar. */
public enum Kit implements StringIdentifiable {
    /** The best of everything, all spells and all tidewells of the Skerry. */
    SHOWCASE("showcase") {
        @Override
        void outfit(ServerPlayerEntity player) {
            fillHotbar(player, List.of(
                    new ItemStack(ModItems.WANDS.get(WandKind.LODESTAR)), new ItemStack(ModItems.BROOMS.get(BroomKind.PEREGRINE)),
                    new ItemStack(ModItems.FOGWEAVE_MANTLE), new ItemStack(ModItems.SOUNDINGS_CHART), new ItemStack(ModItems.EBBGLASS),
                    new ItemStack(ModItems.GLIMJAR), new ItemStack(ModItems.MOONSALT, MOONSALT), new ItemStack(ModItems.BREWS.get(Brew.FAIRWIND_CORDIAL))));
            WizardDataManager.update(player, data -> {
                for (SkerryWell well : SkerryWell.values()) {
                    data = data.withTidewell(well.id());
                }
                return data.withSpellsLearned(SpellCatalog.allIds()).refreshed();
            });
        }
    },
    /** Ready for a match, in the colours of the player's House. */
    SEEKER("seeker") {
        @Override
        void outfit(ServerPlayerEntity player) {
            House house = WizardDataManager.get(player).house().orElse(House.COMET);
            wear(player, EquipmentSlot.HEAD, ModItems.FLYING_GOGGLES);
            wear(player, EquipmentSlot.CHEST, ModItems.JERSEYS.get(house));
            wear(player, EquipmentSlot.LEGS, ModItems.FLYING_BREECHES);
            wear(player, EquipmentSlot.FEET, ModItems.FLYING_BOOTS);
            fillHotbar(player, List.of(new ItemStack(ModItems.BROOMS.get(BroomKind.PEREGRINE)), new ItemStack(ModItems.STORM_PADDLE), new ItemStack(ModItems.CINDER)));
        }
    };

    private static final int MOONSALT = 16;
    private static final SoundMix HANDED_OUT = SoundMix.of(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), 1.0F, 1.1F).and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2F, 1.2F)
            .and(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.4F, 1.5F);

    private final String name;

    Kit(String name) {
        this.name = name;
    }

    abstract void outfit(ServerPlayerEntity player);

    public void give(ServerPlayerEntity player) {
        outfit(player);
        player.getInventory().selectedSlot = 0;
        player.networkHandler.sendPacket(new UpdateSelectedSlotS2CPacket(0));
        HANDED_OUT.playOn(player);
        SpellVfx.broadcast(player.getServerWorld(), SpellVfxPayload.builder(VfxType.HELIX, VfxPoint.on(player, 0.0)).colors(0xFFD84D, 0xFFF6C8).intensity(0.5F).ticks(26).build());
    }

    /** Puts all of it into the hotbar in this order. What was there moves into the bag, and nothing is given twice. */
    private static void fillHotbar(ServerPlayerEntity player, List<ItemStack> kit) {
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < kit.size(); slot++) {
            ItemStack wanted = kit.get(slot);
            ItemStack before = inventory.getStack(slot);
            if (before.isOf(wanted.getItem()) || player.getEquippedStack(EquipmentSlot.CHEST).isOf(wanted.getItem())) {
                continue;
            }
            int owned = find(inventory, wanted.getItem(), slot + 1);
            if (owned >= 0) {
                inventory.setStack(slot, inventory.getStack(owned));
                inventory.setStack(owned, before);
            } else {
                inventory.setStack(slot, wanted);
                inventory.offerOrDrop(before);
            }
        }
    }

    private static int find(PlayerInventory inventory, Item item, int from) {
        for (int slot = from; slot < inventory.main.size(); slot++) {
            if (inventory.main.get(slot).isOf(item)) {
                return slot;
            }
        }
        return -1;
    }

    private static void wear(ServerPlayerEntity player, EquipmentSlot slot, Item item) {
        ItemStack before = player.getEquippedStack(slot);
        if (before.isOf(item) || EnchantmentHelper.hasAnyEnchantmentsWith(before, EnchantmentEffectComponentTypes.PREVENT_ARMOR_CHANGE)) {
            return;
        }
        int owned = find(player.getInventory(), item, 0);
        player.equipStack(slot, owned >= 0 ? player.getInventory().removeStack(owned) : new ItemStack(item));
        player.getInventory().offerOrDrop(before);
    }

    @Override
    public String asString() {
        return name;
    }
}
