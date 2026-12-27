package com.wizardingcraft.gametest.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.SaveLoading;
import net.minecraft.test.TestServer;
import net.minecraft.world.dimension.DimensionOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The server for tests only makes the three worlds of the game. An ordinary one also makes those from data packs, such as the Skerry. */
@Mixin(TestServer.class)
abstract class TestServerMixin {
    @ModifyArg(method = "method_40377", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/dimension/DimensionOptionsRegistryHolder;toConfig(Lnet/minecraft/registry/Registry;)"
                    + "Lnet/minecraft/world/dimension/DimensionOptionsRegistryHolder$DimensionsConfig;"))
    private static Registry<DimensionOptions> wizardingcraft$includeDataPacks(Registry<DimensionOptions> none,
                                                                              @Local(argsOnly = true) SaveLoading.LoadContextSupplierContext context) {
        return context.dimensionsRegistryManager().get(RegistryKeys.DIMENSION);
    }
}
