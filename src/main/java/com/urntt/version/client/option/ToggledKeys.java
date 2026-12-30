package com.urntt.version.client.option;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;

/**
 * The keys that {@link NewerOption#SNEAK_TOGGLE}, {@link NewerOption#SPRINT_TOGGLE}, {@link NewerOption#ATTACK_TOGGLE}, and
 * {@link NewerOption#USE_TOGGLE} switch: pressing one turns it on until it is pressed again. A screen releases every key;
 * those for sneaking, sprinting, and attacking go on when it closes, but only keys of the keyboard.
 */
public final class ToggledKeys {
	/** The keys a screen has released that go on when it closes. */
	private static final List<KeyBinding> INTERRUPTED = new ArrayList<>();

	private ToggledKeys() {
	}

	/** Whether pressing {@code key} switches it, instead of holding it. */
	public static boolean isToggled(final KeyBinding key) {
		GameSettings keys = Minecraft.getMinecraft().gameSettings;
		// Vanilla makes its settings before the mod's own.
		if (keys == null) {
			return false;
		}
		return key == keys.keyBindSneak && NewerOption.SNEAK_TOGGLE.isOn() || key == keys.keyBindSprint && NewerOption.SPRINT_TOGGLE.isOn()
				|| key == keys.keyBindAttack && NewerOption.ATTACK_TOGGLE.isOn() || key == keys.keyBindUseItem && NewerOption.USE_TOGGLE.isOn();
	}

	/** Called before {@code key} is released because a screen opens. */
	public static void onReleased(final KeyBinding key) {
		boolean goesOn = key != Minecraft.getMinecraft().gameSettings.keyBindUseItem && key.getKeyCode() > 0;
		if (goesOn && key.isKeyDown() && isToggled(key) && !INTERRUPTED.contains(key)) {
			INTERRUPTED.add(key);
		}
	}

	/** Called when a screen has closed and nothing took its place. */
	public static void onScreenClosed() {
		for (KeyBinding key : INTERRUPTED) {
			if (isToggled(key) && !key.isKeyDown()) {
				KeyBinding.setKeyBindState(key.getKeyCode(), true);
			}
		}
		INTERRUPTED.clear();
	}

	/** Releases the keys, as a new life starts without them. */
	public static void reset() {
		INTERRUPTED.clear();
		GameSettings keys = Minecraft.getMinecraft().gameSettings;
		for (KeyBinding key : new KeyBinding[] {keys.keyBindSneak, keys.keyBindSprint, keys.keyBindAttack, keys.keyBindUseItem}) {
			if (isToggled(key) && key.isKeyDown()) {
				// Pressing it once more.
				KeyBinding.setKeyBindState(key.getKeyCode(), true);
			}
		}
	}
}
