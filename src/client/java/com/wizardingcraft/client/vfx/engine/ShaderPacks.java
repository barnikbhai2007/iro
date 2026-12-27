package com.wizardingcraft.client.vfx.engine;

import com.wizardingcraft.WizardingCraft;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandleProxies;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.BooleanSupplier;

/** Knows whether Iris draws the world with a shader pack right now. This mod works without Iris, so it looks for it by name. */
public final class ShaderPacks {
    private static final BooleanSupplier IN_USE = askIris();

    private ShaderPacks() {
    }

    public static boolean inUse() {
        return IN_USE.getAsBoolean();
    }

    private static BooleanSupplier askIris() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) {
            return () -> false;
        }
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object iris = api.getMethod("getInstance").invoke(null);
            MethodHandle question = MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(iris);
            return MethodHandleProxies.asInterfaceInstance(BooleanSupplier.class, question);
        } catch (ReflectiveOperationException problem) {
            WizardingCraft.LOGGER.warn("This version of Iris does not tell whether a shader pack is in use", problem);
            return () -> false;
        }
    }
}
