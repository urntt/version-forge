package com.urntt.version.client;

import com.urntt.version.mixin.client.hud.KeyBindingAccessor;
import java.util.List;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * Key bindings that start on a key of the newer game. In 1.8.9, only the last of several bindings with the same key hears of
 * it, so these come first, which leaves the key to any other binding, such as the zoom of another mod.
 */
public final class SharedKeys {
	/** Mouse buttons are key codes from this one on. */
	private static final int FIRST_MOUSE_BUTTON = -100;

	private SharedKeys() {
	}

	public static KeyBinding register(final String name, final int key, final String category) {
		KeyBinding binding = new KeyBinding(name, key, category);
		ClientRegistry.registerKeyBinding(binding);
		List<KeyBinding> all = KeyBindingAccessor.version$all();
		all.remove(binding);
		all.add(0, binding);
		KeyBinding.resetKeyBindingArrayAndHash();
		return binding;
	}

	/** Whether {@code binding} is on the key with the number {@code key}, for screens, where no binding hears of a key. */
	public static boolean isKey(final KeyBinding binding, final int key) {
		return key != Keyboard.KEY_NONE && binding.getKeyCode() == key;
	}

	/** The same for a mouse button. */
	public static boolean isButton(final KeyBinding binding, final int button) {
		return binding.getKeyCode() == button + FIRST_MOUSE_BUTTON;
	}

	/** Whether the key itself is down, no matter which binding hears of it. */
	public static boolean isHeld(final KeyBinding binding) {
		return isHeld(binding.getKeyCode());
	}

	static boolean isHeld(final int key) {
		return key < 0 ? Mouse.isButtonDown(key - FIRST_MOUSE_BUTTON) : key != Keyboard.KEY_NONE && Keyboard.isKeyDown(key);
	}
}
