package com.urntt.version.client.assets;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.Feature;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import org.lwjgl.input.Keyboard;

/**
 * Lets the client game tests, which live in another package, see which of the newer release's files are there, and use
 * the screen about them. Call it on the client thread.
 */
public final class NewerAssetsAccess {
	private NewerAssetsAccess() {
	}

	private static NewerAssets assets() {
		return ClientProxy.newerAssets().assets();
	}

	/** Answers for the player, so that nothing asks during the other tests. */
	public static void allowDownloads(final boolean allowed) {
		assets().allow(allowed);
	}

	public static boolean areDownloadsAllowed() {
		return assets().isAllowed();
	}

	/** Makes it as if the player had never answered, in this session and before. */
	public static void forgetAnswer() {
		try {
			Files.deleteIfExists(Minecraft.getMinecraft().mcDataDir.toPath().resolve(NewerFileStore.FOLDER).resolve("download.json"));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Makes it as if the game had just started: the player may be asked again unless they have answered. */
	public static void askAgain() {
		assets().setAsked(false);
	}

	/** The paths of the files that are missing. */
	public static List<String> missing() {
		List<String> paths = new ArrayList<>();
		for (NewerFile file : assets().missing()) {
			paths.add(file.path());
		}
		return paths;
	}

	/** Makes it as if the mod had never got the names in {@code language}. */
	public static void forgetLanguage(final String language) {
		NewerFile file = assets().files().language(language.toLowerCase(Locale.ROOT));
		NewerFileStore store = (NewerFileStore) field(assets(), "store");
		((Set<?>) field(store, "present")).remove(file);
		try {
			Files.deleteIfExists(store.pathOf(file));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static Object field(final Object owner, final String name) {
		try {
			Field field = owner.getClass().getDeclaredField(name);
			field.setAccessible(true);
			return field.get(owner);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	/** Starts to download what is missing, without asking. */
	public static void startDownload() {
		assets().startDownload();
	}

	public static boolean isDownloadOver() {
		return assets().startDownload().isOver();
	}

	/** How many files the running download has got. */
	public static int downloaded() {
		return assets().startDownload().done();
	}

	/** Whether the newer textures of {@code feature} are in use. */
	public static boolean areNewerTexturesActive(final Feature feature) {
		return ClientProxy.newerAssets().newerTextures().isActive(feature);
	}

	/** 1.8.9's names of the textures that change with the newer release's when {@code feature} does. */
	public static Set<String> replacedTextures(final Feature feature) {
		Set<String> names = new TreeSet<>();
		for (String name : replacedTextures()) {
			RebuiltTextures.Rebuilt rebuilt = RebuiltTextures.all().get(name);
			if (rebuilt == null ? feature.id().equals(assets().files().userOfReplacement(name)) : rebuilt.feature() == feature) {
				names.add(name);
			}
		}
		return names;
	}

	/** 1.8.9's names of the textures that change with the newer release's. */
	public static Set<String> replacedTextures() {
		Set<String> names = new TreeSet<>(assets().files().replacements().keySet());
		names.addAll(RebuiltTextures.all().keySet());
		return names;
	}

	/** The files that take the place of 1.8.9's textures as they are, by the names in 1.8.9. */
	public static Map<String, byte[]> replacements() {
		Map<String, byte[]> files = new TreeMap<>();
		assets().files().replacements().forEach((name, newer) -> files.put(name, texture(newer)));
		return files;
	}

	/** Whether the file that takes the place of 1.8.9's texture {@code name} is there. */
	public static boolean isThere(final String name) {
		String newer = assets().files().replacements().get(name);
		return newer != null && assets().has(assets().files().texture(newer));
	}

	/** The newer release's texture {@code name}, as the mod reads it. */
	public static byte[] texture(final String name) {
		try {
			return assets().readTexture(assets().files().texture(name));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** The mod's sound events with the files of the newer release that each chooses from. */
	public static Map<String, List<String>> soundEvents() {
		Map<String, List<String>> events = new TreeMap<>();
		for (String event : assets().files().soundEvents().keySet()) {
			events.put(event, filesOf(event));
		}
		return events;
	}

	/** The files each event of the newer release's sounds chooses from. */
	public static List<String> filesOf(final String event) {
		List<String> paths = new ArrayList<>();
		for (NewerFile file : assets().files().filesOf(event)) {
			paths.add(file.path());
		}
		return paths;
	}

	/** The songs for the music event {@code event}, each as the game knows it, with its volume. */
	public static List<String> songs(final String event) {
		List<String> songs = new ArrayList<>();
		for (Song song : assets().files().songs(event)) {
			songs.add(song.location() + " " + (double) song.volume());
		}
		return songs;
	}

	/** How many of the songs the player has. */
	public static int songsThere() {
		int count = 0;
		for (NewerFile file : assets().files().later().get(Features.MUSIC.id())) {
			count += assets().has(file) ? 1 : 0;
		}
		return count;
	}

	/** Presses the button with {@code caption}. */
	public static void press(final NewerAssetsScreen screen, final String caption) {
		for (GuiButton button : buttons(screen)) {
			if (button.displayString.equals(caption)) {
				screen.actionPerformed(button);
				return;
			}
		}
		throw new AssertionError("there is no button " + caption + " among " + captions(screen));
	}

	public static List<String> captions(final NewerAssetsScreen screen) {
		List<String> captions = new ArrayList<>();
		for (GuiButton button : buttons(screen)) {
			captions.add(button.displayString);
		}
		return captions;
	}

	/** The text of {@code screen}. */
	public static List<String> lines(final NewerAssetsScreen screen) {
		return screen.lines();
	}

	private static List<GuiButton> buttons(final NewerAssetsScreen screen) {
		return screen.buttons();
	}

	public static void escape(final NewerAssetsScreen screen) throws IOException {
		screen.keyTyped('\0', Keyboard.KEY_ESCAPE);
	}

	/** How many pixels lie between the end of the text and the buttons; negative if they overlap. */
	public static int roomBelowText(final NewerAssetsScreen screen, final FontRenderer font) {
		return screen.buttons().get(0).yPosition - screen.textTop() - screen.lines().size() * font.FONT_HEIGHT;
	}
}
