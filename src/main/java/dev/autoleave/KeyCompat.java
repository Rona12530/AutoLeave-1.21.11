package dev.autoleave;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;

/** Minecraft 1.21.11: категорія клавіші це окремий об'єкт KeyBinding.Category. */
public final class KeyCompat {
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("autoleave", "main"));

    private KeyCompat() {
    }

    public static KeyBinding create(String translationKey, int keyCode) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                translationKey, InputUtil.Type.KEYSYM, keyCode, CATEGORY));
    }
}
