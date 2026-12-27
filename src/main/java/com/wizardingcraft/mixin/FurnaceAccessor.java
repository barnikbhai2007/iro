package com.wizardingcraft.mixin;

import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a spell heat a furnace that has no fuel in it. */
@Mixin(AbstractFurnaceBlockEntity.class)
public interface FurnaceAccessor {
    @Accessor("burnTime")
    int wizardingcraft$getBurnTime();

    @Accessor("burnTime")
    void wizardingcraft$setBurnTime(int ticks);

    /** The full length of the current fire, which the flame in the furnace's screen is measured against. */
    @Accessor("fuelTime")
    void wizardingcraft$setFuelTime(int ticks);
}
