package com.urntt.version.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;

/** {@link Features#GUI_SCALE}: every size of the interface that fits on the screen, as in 26.4.1 ({@code Options.guiScale}). */
public final class GuiScales {
	/** As large as possible. */
	private static final int AUTO = 0;
	private static final int SMALLEST_WIDTH = 320;
	private static final int SMALLEST_HEIGHT = 240;

	private GuiScales() {
	}

	public static boolean areAllThere() {
		return VersionRules.client(Features.GUI_SCALE) == GameVersion.V26_4_1;
	}

	/** The size that follows {@code scale} when the button is clicked. */
	public static int next(final int scale, final int step) {
		Minecraft minecraft = Minecraft.getMinecraft();
		int largest = Math.max(1, Math.min(minecraft.displayWidth / SMALLEST_WIDTH, minecraft.displayHeight / SMALLEST_HEIGHT));
		return Math.floorMod(Math.min(scale, largest) + step, largest + 1);
	}

	public static String label(final int scale) {
		return scale == AUTO ? I18n.format("options.guiScale.auto") : Integer.toString(scale);
	}

	/** Lets the open screen adapt after the feature has changed how large the interface is. */
	public static void refresh() {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.currentScreen == null) {
			return;
		}
		ScaledResolution screen = new ScaledResolution(minecraft);
		if (minecraft.currentScreen.width != screen.getScaledWidth() || minecraft.currentScreen.height != screen.getScaledHeight()) {
			minecraft.currentScreen.onResize(minecraft, screen.getScaledWidth(), screen.getScaledHeight());
		}
	}
}
