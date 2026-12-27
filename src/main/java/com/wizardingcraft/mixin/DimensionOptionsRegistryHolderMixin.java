package com.wizardingcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.serialization.Lifecycle;
import com.wizardingcraft.world.SkerryRealm;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.dimension.DimensionOptions;
import net.minecraft.world.dimension.DimensionOptionsRegistryHolder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

/** The game warns of "experimental settings" in every world with a fourth dimension. The Skerry is no experiment. */
@Mixin(DimensionOptionsRegistryHolder.class)
abstract class DimensionOptionsRegistryHolderMixin {
    @Shadow
    @Final
    private Map<RegistryKey<DimensionOptions>, DimensionOptions> dimensions;

    @ModifyReturnValue(method = "getLifecycle", at = @At("RETURN"))
    private static Lifecycle wizardingcraft$trustTheSkerry(Lifecycle lifecycle, RegistryKey<DimensionOptions> key, DimensionOptions options) {
        return SkerryRealm.WORLD.getValue().equals(key.getValue()) ? Lifecycle.stable() : lifecycle;
    }

    /** Worlds count as stable if they have exactly the dimensions of the game. The Skerry may be there too. */
    @ModifyExpressionValue(method = "toConfig",
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/dimension/DimensionOptionsRegistryHolder;VANILLA_KEY_COUNT:I"))
    private int wizardingcraft$countTheSkerry(int count, Registry<DimensionOptions> existing) {
        boolean there = existing.containsId(SkerryRealm.WORLD.getValue())
                || dimensions.keySet().stream().anyMatch(key -> SkerryRealm.WORLD.getValue().equals(key.getValue()));
        return there ? count + 1 : count;
    }
}
