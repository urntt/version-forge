package com.urntt.version.client.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiButton;
import org.lwjgl.input.Keyboard;

/**
 * Lets the client game tests, which live in another package, inspect the configuration screens and click their buttons
 * the way the mouse does. Call it on the client thread; a button must be in view and drawn before it is clicked.
 */
public final class ConfigScreenAccess {
	private ConfigScreenAccess() {
	}

	/** The buttons in the screen's list by name: usually the translation key of their caption. */
	public static Map<String, GuiButton> buttons(final VersionConfigScreen screen) {
		return screen.buttons();
	}

	/** The wrapped lines of the tooltip of the button {@code name}. */
	public static List<String> tooltipLines(final VersionConfigScreen screen, final String name) {
		return screen.tooltipLines(name);
	}

	/** Scrolls the row of the button {@code name} into view; it is drawn there from the next frame on. */
	public static void scrollTo(final VersionConfigScreen screen, final String name) {
		screen.scrollTo(name);
	}

	/** Presses and releases the left mouse button over the center of the button {@code name}. */
	public static void click(final VersionConfigScreen screen, final String name) {
		GuiButton button = screen.buttons().get(name);
		if (button == null) {
			throw new AssertionError("the settings screen has no button " + name + ", only " + screen.buttons().keySet());
		}
		int x = button.xPosition + button.width / 2;
		int y = button.yPosition + button.height / 2;
		try {
			screen.mouseClicked(x, y, 0);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		screen.mouseReleased(x, y, 0);
	}

	/** Presses Escape on the settings. */
	public static void escape(final VersionConfigScreen screen) {
		screen.keyTyped('\0', Keyboard.KEY_ESCAPE);
	}

	/** Presses "Add" on the server list and types {@code address} into the new entry. */
	public static void addServer(final ServerListScreen screen, final String address) throws IOException {
		click(screen, screen.addButton());
		for (char c : address.toCharArray()) {
			screen.keyTyped(c, Keyboard.KEY_NONE);
		}
	}

	/** Whether each entry of the server list is a valid address, in order. */
	public static List<Boolean> validity(final ServerListScreen screen) {
		return screen.validity();
	}

	/** Presses "Done" on the server list, which does nothing while an entry is invalid. */
	public static void save(final ServerListScreen screen) throws IOException {
		click(screen, screen.doneButton());
	}

	/** Presses Escape on the server list. */
	public static void cancel(final ServerListScreen screen) throws IOException {
		screen.keyTyped('\0', Keyboard.KEY_ESCAPE);
	}

	private static void click(final ServerListScreen screen, final GuiButton button) throws IOException {
		int x = button.xPosition + button.width / 2;
		int y = button.yPosition + button.height / 2;
		screen.mouseClicked(x, y, 0);
		screen.mouseReleased(x, y, 0);
	}
}
