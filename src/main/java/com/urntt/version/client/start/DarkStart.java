package com.urntt.version.client.start;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.urntt.version.VersionMod;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.client.option.NewerOption;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;

/**
 * {@link NewerOption#MONOCHROME_LOGO}: a black screen with a white logo while the game starts, like 26.4.1's
 * ({@code LoadingOverlay}). The game shows it before there are mods, so this only reads what the mod wrote down the last time.
 */
public final class DarkStart {
	/** Where Mojang's logo is, black and red on white. */
	private static final String LOGO = "textures/gui/title/mojang.png";
	private static final int WHITE = 0xFFFFFF;
	private static final int BLACK = 0x000000;
	private static final int OPAQUE = 0xFF000000;
	private static final int CHANNEL = 0xFF;
	private static final int RED_SHIFT = 16;
	private static final int GREEN_SHIFT = 8;

	private static Boolean isOn;

	private DarkStart() {
	}

	/** Whether the game starts this way, as of the last time the settings changed. */
	public static synchronized boolean isOn() {
		if (isOn == null) {
			isOn = read(VersionConfig.pathIn(new File(Minecraft.getMinecraft().mcDataDir, "config")));
		}
		return isOn;
	}

	static boolean read(final Path path) {
		if (Files.notExists(path)) {
			return false;
		}
		try {
			JsonElement settings = new JsonParser().parse(new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
			JsonElement dark = settings.isJsonObject() ? settings.getAsJsonObject().get(VersionConfig.DARK_START) : null;
			return dark != null && dark.isJsonPrimitive() && dark.getAsBoolean();
		} catch (IOException | JsonParseException e) {
			LogManager.getLogger(VersionMod.MOD_ID).warn("Could not read how the game starts from {}", path, e);
			return false;
		}
	}

	/** The color of something that Forge draws, unless the player has chosen another one in {@code splash.properties}. */
	public static int color(final String name, final int chosen, final int usual) {
		if (chosen != usual || !isOn()) {
			return chosen;
		}
		// Forge multiplies the logos by the color of the background, which stays white for them.
		return "background".equals(name) || "font".equals(name) || "bar".equals(name) || "barBorder".equals(name) ? WHITE : BLACK;
	}

	/** Whether the window is black instead of the color that Forge clears it with. */
	public static boolean isBlack(final float red, final float green, final float blue) {
		return red == 1.0F && green == 1.0F && blue == 1.0F && isOn();
	}

	public static boolean isLogo(final ResourceLocation location) {
		return LOGO.equals(location.getResourcePath());
	}

	/** A color of the logo in white on black: where a pixel is not white, it is the logo. */
	static int monochrome(final int color) {
		int least = Math.min(color >> RED_SHIFT & CHANNEL, Math.min(color >> GREEN_SHIFT & CHANNEL, color & CHANNEL));
		int light = CHANNEL - least;
		return OPAQUE | light << RED_SHIFT | light << GREEN_SHIFT | light;
	}

	/** The color of a pixel of {@code image}, which is at {@code location}. */
	public static int pixel(final BufferedImage image, final int x, final int y, final ResourceLocation location) {
		int color = image.getRGB(x, y);
		return isLogo(location) && isOn() ? monochrome(color) : color;
	}

	/** Changes the whole logo. */
	public static BufferedImage logo(final BufferedImage usual) {
		if (!isOn()) {
			return usual;
		}
		BufferedImage dark = new BufferedImage(usual.getWidth(), usual.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < usual.getHeight(); y++) {
			for (int x = 0; x < usual.getWidth(); x++) {
				dark.setRGB(x, y, monochrome(usual.getRGB(x, y)));
			}
		}
		return dark;
	}
}
