package com.wizardingcraft.mixin;

import net.minecraft.entity.projectile.PersistentProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Tells whether an arrow or a trident sticks in something. */
@Mixin(PersistentProjectileEntity.class)
public interface ArrowAccessor {
    @Accessor("inGround")
    boolean wizardingcraft$isStuck();
}
