package com.wizardingcraft.world.build;

import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.decoration.GlowItemFrameEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtFloat;
import net.minecraft.nbt.NbtList;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.function.Supplier;

/** What makes a shop out of a house: letters over the door, wares on the walls and dressed dummies. */
public final class Furnishings {
    private static final int NO_SLOT_CAN_BE_CHANGED = 4144959;
    private static final int WIDEST = 400;

    private Furnishings() {
    }

    /** Letters on a wall, in the language of whoever reads them. Their foot is where the resident stands. */
    public static Blueprint.Arrival sign(String key, float size, int rgb) {
        return (world, place, yaw) -> {
            DisplayEntity.TextDisplayEntity sign = EntityType.TEXT_DISPLAY.create(world);
            if (sign == null) {
                return null;
            }
            NbtCompound nbt = new NbtCompound();
            nbt.putString("text", Text.Serialization.toJsonString(Text.translatable(key).withColor(rgb), world.getRegistryManager()));
            nbt.putString("alignment", "center");
            nbt.putString("billboard", "fixed");
            nbt.putInt("line_width", WIDEST);
            nbt.putInt("background", 0);
            nbt.putBoolean("shadow", true);
            NbtCompound shape = new NbtCompound();
            shape.put("translation", floats(0.0F, 0.0F, 0.0F));
            shape.put("left_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
            shape.put("scale", floats(size, size, size));
            shape.put("right_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
            nbt.put("transformation", shape);
            NbtCompound light = new NbtCompound();
            light.putInt("sky", 15);
            light.putInt("block", 13);
            nbt.put("brightness", light);
            sign.readNbt(nbt);
            return sign;
        };
    }

    private static NbtList floats(float... values) {
        NbtList list = new NbtList();
        for (float value : values) {
            list.add(NbtFloat.of(value));
        }
        return list;
    }

    /** Something on show, which hangs on the wall behind it and which nobody can take away. */
    public static Blueprint.Arrival shown(Supplier<ItemStack> ware) {
        return (world, place, yaw) -> {
            ItemFrameEntity frame = new GlowItemFrameEntity(world, BlockPos.ofFloored(place), Direction.fromRotation(yaw));
            frame.setInvisible(true);
            frame.setInvulnerable(true);
            NbtCompound nbt = new NbtCompound();
            frame.writeCustomDataToNbt(nbt);
            nbt.put("Item", ware.get().encode(world.getRegistryManager()));
            nbt.putBoolean("Fixed", true);
            frame.readCustomDataFromNbt(nbt);
            return frame;
        };
    }

    /** A dummy in the robes of a House. */
    public static Blueprint.Arrival dressed(House house) {
        return (world, place, yaw) -> {
            ArmorStandEntity stand = EntityType.ARMOR_STAND.create(world);
            if (stand == null) {
                return null;
            }
            NbtCompound nbt = new NbtCompound();
            nbt.putInt("DisabledSlots", NO_SLOT_CAN_BE_CHANGED);
            nbt.putBoolean("ShowArms", true);
            stand.readCustomDataFromNbt(nbt);
            stand.setInvulnerable(true);
            ModItems.ROBES.get(house).forEach((type, piece) -> stand.equipStack(type.getEquipmentSlot(), new ItemStack(piece)));
            return stand;
        };
    }
}
