package com.wizardingcraft.mixin;

import com.wizardingcraft.block.entity.ClockworkStairBlockEntity;
import com.wizardingcraft.clockwork.ClockworkStairs;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Mixin(World.class)
abstract class WorldMixin implements ClockworkStairs.Holder {
    @Unique
    private final List<ClockworkStairBlockEntity> wizardingcraft$stairs = new CopyOnWriteArrayList<>();

    @Override
    public List<ClockworkStairBlockEntity> wizardingcraft$stairs() {
        return wizardingcraft$stairs;
    }
}
