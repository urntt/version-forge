package com.urntt.version.client;

import com.urntt.version.client.debug.DebugKeys;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.mixin.client.hud.KeyBindingAccessor;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

/**
 * Keys that 1.8.9 does not let the player choose, unlike 26.4.1: what F1, F3, and F4 do, each key that does something
 * together with F3, and the button for the menu of spectators. Vanilla still does what it does with them, but is told the key
 * that it expects.
 *
 * <p>Vanilla's table of keys does not know them, as it only has room for one binding of each key.
 */
public enum GameKey {
	TOGGLE_GUI(Keyboard.KEY_F1, Role.ALONE),
	/** How a spectated mob sees the world. */
	TOGGLE_SHADER(Keyboard.KEY_F4, Role.ALONE),
	SPECTATOR_MENU(GameKey.MIDDLE_BUTTON, Role.ALONE),
	DEBUG_SCREEN(Keyboard.KEY_F3, Role.DEBUG),
	/** What is held for all of those after it. */
	COMBINATION(Keyboard.KEY_F3, Role.DEBUG),
	CRASH(Keyboard.KEY_C, Role.COMBINED),
	RELOAD_CHUNKS(Keyboard.KEY_A, Role.COMBINED),
	HITBOXES(Keyboard.KEY_B, Role.COMBINED),
	COPY_LOCATION(Keyboard.KEY_C, Features.DEBUG_KEYS),
	CLEAR_CHAT(Keyboard.KEY_D, Role.COMBINED),
	RENDER_DISTANCE(Keyboard.KEY_F, Role.COMBINED),
	CHUNK_BORDERS(Keyboard.KEY_G, Features.DEBUG_KEYS),
	ADVANCED_TOOLTIPS(Keyboard.KEY_H, Role.COMBINED),
	COPY_TARGET(Keyboard.KEY_I, Features.DEBUG_KEYS),
	SPECTATE(Keyboard.KEY_N, Features.MODE_SWITCHER),
	PAUSE(Keyboard.KEY_P, Role.COMBINED),
	HELP(Keyboard.KEY_Q, Features.DEBUG_KEYS),
	RELOAD_RESOURCES(Keyboard.KEY_T, Role.COMBINED),
	SWITCH_MODE(Keyboard.KEY_F4, Features.MODE_SWITCHER);

	/** What the player's key has to do with others. */
	private enum Role {
		/** It works by itself, and is in vanilla's category for the rest. */
		ALONE,
		/** It works by itself. */
		DEBUG,
		/** It works while {@link GameKey#COMBINATION} is held, so the same key can do something else without it. */
		COMBINED
	}

	static final int MIDDLE_BUTTON = -98;
	private static final String CATEGORY = "key.categories.misc";
	public static final String DEBUG_CATEGORY = "key.category.version.debug";

	private final int usualKey;
	private final Role role;
	/** What the key belongs to, or {@code null} if 1.8.9 has it. */
	private final Feature feature;
	private final KeyBinding binding;

	GameKey(final int usualKey, final Role role) {
		this(usualKey, role, null);
	}

	GameKey(final int usualKey, final Feature feature) {
		this(usualKey, Role.COMBINED, feature);
	}

	GameKey(final int usualKey, final Role role, final Feature feature) {
		this.usualKey = usualKey;
		this.role = role;
		this.feature = feature;
		this.binding = new KeyBinding("key.version." + this.name().toLowerCase(Locale.ROOT), usualKey,
				role == Role.ALONE ? CATEGORY : DEBUG_CATEGORY);
	}

	/** Shows them in the controls and has the game save them, but leaves the keys to all other bindings. */
	static void register() {
		for (GameKey key : values()) {
			ClientRegistry.registerKeyBinding(key.binding);
			KeyBindingAccessor.version$all().remove(key.binding);
		}
		KeyBinding.resetKeyBindingArrayAndHash();
	}

	/** The translation key of what it is called in the controls. */
	public String nameKey() {
		return this.binding.getKeyDescription();
	}

	/** The key right now: vanilla's while the mod is off. */
	private int key() {
		return ClientProxy.controller().isEnabled() ? this.binding.getKeyCode() : this.usualKey;
	}

	/** What the key is called on the player's keyboard. */
	public String keyName() {
		return GameSettings.getKeyDisplayString(this.key());
	}

	/** Whether this is on the key or button with the number {@code key}. */
	public boolean is(final int key) {
		return key != Keyboard.KEY_NONE && this.key() == key;
	}

	public boolean isHeld() {
		return SharedKeys.isHeld(this.key());
	}

	private boolean works() {
		return this.feature == null || DebugKeys.isNewer(this.feature);
	}

	/** Whether {@code key} does something together with the key for combinations. */
	public static boolean isCombined(final int key) {
		return Arrays.stream(values()).anyMatch(each -> each.role == Role.COMBINED && each.works() && each.is(key));
	}

	/** Returns the key that vanilla expects for what {@code key} does, or none if it does nothing that vanilla knows. */
	public static int vanillaKey(final int key) {
		boolean isCombination = COMBINATION.isHeld();
		boolean isVanillas = false;
		for (GameKey each : values()) {
			if (each != COMBINATION && (isCombination || each.role != Role.COMBINED) && each.works()) {
				if (each.is(key) && each != CRASH) {
					// The one that comes with the combination is the one meant.
					if (isCombination && each.role != Role.COMBINED && isCombined(key)) {
						continue;
					}
					return each.feature == null ? each.usualKey : Keyboard.KEY_NONE;
				}
				isVanillas |= each.usualKey == key;
			}
		}
		return isVanillas ? Keyboard.KEY_NONE : key;
	}

	/** Whether the controls should warn that two bindings have the same key. */
	public static boolean mayConflict(final KeyBinding first, final KeyBinding second) {
		GameKey one = of(first);
		GameKey other = of(second);
		if (one == null && other == null) {
			return true;
		}
		boolean isCombined = one != null && one.role == Role.COMBINED;
		boolean isOtherCombined = other != null && other.role == Role.COMBINED;
		boolean areUsual = first.getKeyCode() == first.getKeyCodeDefault() && second.getKeyCode() == second.getKeyCodeDefault();
		return isCombined == isOtherCombined && !areUsual;
	}

	private static GameKey of(final KeyBinding binding) {
		return Arrays.stream(values()).filter(key -> key.binding == binding).findFirst().orElse(null);
	}
}
