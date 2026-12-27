package com.wizardingcraft.mixin;

import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.inventory.ContainerLock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a spell undo the lock on a chest. */
@Mixin(LockableContainerBlockEntity.class)
public interface ContainerLockAccessor {
    @Accessor("lock")
    ContainerLock wizardingcraft$getLock();

    @Accessor("lock")
    void wizardingcraft$setLock(ContainerLock lock);
}
