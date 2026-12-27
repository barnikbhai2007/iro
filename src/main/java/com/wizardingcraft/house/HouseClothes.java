package com.wizardingcraft.house;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.registry.ModAttributes;
import com.wizardingcraft.registry.ModItems;
import net.minecraft.component.EnchantmentEffectComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The robes and match jerseys of the four Houses, and the uniform of those who fly. */
public final class HouseClothes {
    /** The pieces of a set of robes. All four together hold another 50 mana. */
    public static final Map<ArmorItem.Type, String> PIECES = pieces();
    private static final int DURABILITY = 18;
    private static final int ENCHANTABILITY = 20;

    /** Clothes that belong to a House. */
    public static class HouseClothesItem extends ArmorItem {
        private final House house;

        public HouseClothesItem(House house, RegistryEntry<ArmorMaterial> material, Type type, Settings settings) {
            super(material, type, settings);
            this.house = house;
        }

        public House house() {
            return house;
        }
    }

    private HouseClothes() {
    }

    private static Map<ArmorItem.Type, String> pieces() {
        Map<ArmorItem.Type, String> pieces = new EnumMap<>(ArmorItem.Type.class);
        pieces.put(ArmorItem.Type.HELMET, "hood");
        pieces.put(ArmorItem.Type.CHESTPLATE, "robes");
        pieces.put(ArmorItem.Type.LEGGINGS, "leggings");
        pieces.put(ArmorItem.Type.BOOTS, "boots");
        return Collections.unmodifiableMap(pieces);
    }

    private static int manaOf(ArmorItem.Type type) {
        return type == ArmorItem.Type.CHESTPLATE ? 20 : 10;
    }

    private static int armorOf(ArmorItem.Type type) {
        return switch (type) {
            case HELMET, BOOTS -> 2;
            case LEGGINGS -> 4;
            case CHESTPLATE, BODY -> 5;
        };
    }

    /** @param name also the name of the textures, such as {@code textures/models/armor/kiln_layer_1.png} */
    public static RegistryEntry<ArmorMaterial> material(String name) {
        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            defense.put(type, armorOf(type));
        }
        return Registry.registerReference(Registries.ARMOR_MATERIAL, WizardingCraft.id(name), new ArmorMaterial(defense, ENCHANTABILITY,
                SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, () -> Ingredient.ofItems(Items.WHITE_WOOL, Items.LEATHER),
                List.of(new ArmorMaterial.Layer(WizardingCraft.id(name))), 0.0F, 0.0F));
    }

    public static Item.Settings robeSettings(ArmorItem.Type type) {
        return settings(type).attributeModifiers(modifiers(type).add(ModAttributes.MAX_MANA,
                new EntityAttributeModifier(WizardingCraft.id("robes." + type.getName()), manaOf(type), EntityAttributeModifier.Operation.ADD_VALUE),
                AttributeModifierSlot.forEquipmentSlot(type.getEquipmentSlot())).build());
    }

    /** What flyers wear is light and lets them run a little faster. */
    public static Item.Settings uniformSettings(ArmorItem.Type type) {
        return settings(type).attributeModifiers(modifiers(type).add(EntityAttributes.GENERIC_MOVEMENT_SPEED,
                new EntityAttributeModifier(WizardingCraft.id("uniform." + type.getName()), 0.02, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                AttributeModifierSlot.forEquipmentSlot(type.getEquipmentSlot())).build());
    }

    private static Item.Settings settings(ArmorItem.Type type) {
        return new Item.Settings().maxDamage(type.getMaxDamage(DURABILITY));
    }

    private static AttributeModifiersComponent.Builder modifiers(ArmorItem.Type type) {
        return AttributeModifiersComponent.builder().add(EntityAttributes.GENERIC_ARMOR,
                new EntityAttributeModifier(WizardingCraft.id("clothes." + type.getName()), armorOf(type), EntityAttributeModifier.Operation.ADD_VALUE),
                AttributeModifierSlot.forEquipmentSlot(type.getEquipmentSlot()));
    }

    /** The House whose clothes somebody wears on their body, if any. */
    public static @Nullable House worn(ItemStack chest) {
        return chest.getItem() instanceof HouseClothesItem clothes ? clothes.house() : null;
    }

    /** Puts the robes of a House on a player. What they wore before goes into their pockets, except robes of another House. */
    public static void dress(ServerPlayerEntity player, House house) {
        ModItems.ROBES.get(house).forEach((type, item) -> {
            EquipmentSlot slot = type.getEquipmentSlot();
            ItemStack before = player.getEquippedStack(slot);
            if (before.isOf(item) || EnchantmentHelper.hasAnyEnchantmentsWith(before, EnchantmentEffectComponentTypes.PREVENT_ARMOR_CHANGE)) {
                return;
            }
            player.equipStack(slot, new ItemStack(item));
            if (!before.isEmpty() && !(before.getItem() instanceof HouseClothesItem)) {
                player.getInventory().offerOrDrop(before);
            }
        });
    }
}
