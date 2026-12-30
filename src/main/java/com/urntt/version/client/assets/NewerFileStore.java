package com.urntt.version.client.assets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.version.VersionMod;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The folder {@code newer-assets} in the game's folder, which the author's mods share: it holds the files of the newer
 * Minecraft release that were found or downloaded, by release, and whether the player allows downloads, so that the
 * player is asked only once.
 */
final class NewerFileStore {
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);
	static final String FOLDER = "newer-assets";
	private static final String CHOICE_FILE = "download.json";
	private static final String CHOICE_KEY = "download";

	private final Path root;
	private final Path files;
	/** The files that are there and were checked. Downloads add to it from their own threads. */
	private final Set<NewerFile> present = ConcurrentHashMap.newKeySet();

	NewerFileStore(final Path gameFolder, final String version) {
		this.root = gameFolder.resolve(FOLDER);
		this.files = this.root.resolve(version);
	}

	Path pathOf(final NewerFile file) {
		return this.files.resolve(file.path());
	}

	boolean has(final NewerFile file) {
		return this.present.contains(file);
	}

	int count() {
		return this.present.size();
	}

	/**
	 * Opens a file that is there. No interrupt stops this stream, unlike those of {@link Files}: the game interrupts the
	 * thread that reads its sounds whenever there is another one to play. With the rest of the file gone, that thread would
	 * look for its end for ever, and the game would wait for the thread.
	 */
	InputStream open(final NewerFile file) throws IOException {
		return new FileInputStream(this.pathOf(file).toFile());
	}

	/** Checks whether {@code file} is in the folder already. */
	boolean lookUp(final NewerFile file) {
		Path path = this.pathOf(file);
		try {
			if (Files.isRegularFile(path) && file.matches(Files.readAllBytes(path))) {
				this.present.add(file);
				return true;
			}
		} catch (IOException e) {
			LOGGER.warn("Could not read {}", path, e);
		}
		return false;
	}

	/** Saves {@code file}, whose content was checked. */
	void save(final NewerFile file, final byte[] content) throws IOException {
		Path path = this.pathOf(file);
		Files.createDirectories(path.getParent());
		// Another game may use the folder at the same time, so the file appears under its name only when it is whole.
		Path written = Files.createTempFile(path.getParent(), "download", null);
		try {
			Files.write(written, content);
			Files.move(written, path, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(written);
		}
		this.present.add(file);
	}

	/** Whether the player allows downloads, or nothing if they have not been asked. */
	Optional<Boolean> downloadChoice() {
		Path path = this.root.resolve(CHOICE_FILE);
		if (!Files.isRegularFile(path)) {
			return Optional.empty();
		}
		try {
			JsonObject choice = new JsonParser().parse(new String(Files.readAllBytes(path), StandardCharsets.UTF_8)).getAsJsonObject();
			return Optional.of(choice.get(CHOICE_KEY).getAsBoolean());
		} catch (IOException | RuntimeException e) {
			// Gson has a different exception for each way in which the file can be wrong.
			LOGGER.warn("Could not read {}, so the player is asked again", path, e);
			return Optional.empty();
		}
	}

	void setDownloadChoice(final boolean download) {
		JsonObject choice = new JsonObject();
		choice.addProperty(CHOICE_KEY, download);
		try {
			Files.createDirectories(this.root);
			Files.write(this.root.resolve(CHOICE_FILE), choice.toString().getBytes(StandardCharsets.UTF_8));
		} catch (IOException e) {
			LOGGER.error("Could not save the choice about downloads", e);
		}
	}
}
