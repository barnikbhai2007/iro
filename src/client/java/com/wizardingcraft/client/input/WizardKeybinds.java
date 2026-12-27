package com.wizardingcraft.client.input;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** The mod's own keys. Players can change them in the Controls menu. */
public final class WizardKeybinds {
    private static final String CATEGORY = "key.wizardingcraft.category";

    /** Held down to show the wheel, let go to choose. */
    public static final KeyBinding SPELL_WHEEL = register("spell_wheel", GLFW.GLFW_KEY_R);
    public static final KeyBinding NEXT_FAVORITE = register("next_favorite", GLFW.GLFW_KEY_V);
    public static final KeyBinding CALL_BROOM = register("call_broom", GLFW.GLFW_KEY_B);

    private WizardKeybinds() {
    }

    /** Loads this class, so that the keys exist before the game reads its options. */
    public static void register() {
        assert SPELL_WHEEL != NEXT_FAVORITE && NEXT_FAVORITE != CALL_BROOM;
    }

    private static KeyBinding register(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.wizardingcraft." + name, InputUtil.Type.KEYSYM, key, CATEGORY));
    }
}
