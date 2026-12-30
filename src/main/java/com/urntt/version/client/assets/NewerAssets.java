package com.urntt.version.client.assets;

import com.urntt.version.VersionMod;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The sounds and textures of the newer Minecraft release that the features use. They come from the player's own copy
 * of that release or, once the player allows it, from Mojang's servers. While a file is missing, the mod plays or shows
 * one of its own instead, which its jar has under the same name.
 */
public final class NewerAssets {
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);

	private final NewerFiles files;
	private final NewerFileStore store;
	private final LocalMinecraft local;
	private final MojangServer server;
	/** Whether the feature or the option with an id follows the newer release right now. */
	private final Predicate<String> isUsed;
	/** Whether a feature followed its newer version in a world, as a server may choose it, while a file for it was missing. */
	private boolean wanted;
	/** Whether the player was asked since the game started, so that one who puts it off is not asked all the time. */
	private boolean asked;
	private Download download;

	NewerAssets(final NewerFiles files, final NewerFileStore store, final LocalMinecraft local, final MojangServer server,
			final Predicate<String> isUsed) {
		this.files = files;
		this.store = store;
		this.local = local;
		this.server = server;
		this.isUsed = isUsed;
	}

	/** Reads the files from the folder, and copies those it lacks from the player's own copy of the newer release. */
	void findLocally() {
		int found = 0;
		for (NewerFile file : this.files.all()) {
			if (this.store.lookUp(file)) {
				continue;
			}
			Optional<byte[]> content = this.local.find(file);
			if (content.isPresent()) {
				try {
					this.store.save(file, content.get());
					found++;
				} catch (IOException e) {
					LOGGER.warn("Could not copy {}", file, e);
				}
			}
		}
		LOGGER.info("Took {} sounds and textures from the installed Minecraft {}, {} of {} are missing", found,
				this.files.minecraftVersion(), this.missing().size(), this.files.all().size());
	}

	NewerFiles files() {
		return this.files;
	}

	boolean has(final NewerFile file) {
		return this.store.has(file);
	}

	/** How many files are there, which only become more. */
	int count() {
		return this.store.count();
	}

	InputStream open(final NewerFile file) throws IOException {
		return this.store.open(file);
	}

	/** The picture in a file that is there, in a form that Java 8 shows as the newer game does. */
	byte[] readTexture(final NewerFile file) throws IOException {
		try (InputStream stream = this.open(file)) {
			return GrayTextures.convert(IOUtils.toByteArray(stream));
		}
	}

	/** The files that are neither in the folder nor in an installed copy of the newer release. */
	List<NewerFile> missing() {
		List<NewerFile> missing = new ArrayList<>();
		for (NewerFile file : this.files.all()) {
			if (!this.store.has(file)) {
				missing.add(file);
			}
		}
		return missing;
	}

	/** Remembers if a feature or an option follows the newer release and lacks a file for it. Called every tick in a world. */
	void tickInWorld() {
		this.wanted = this.wanted || this.lacksFiles();
	}

	private boolean lacksFiles() {
		for (String user : this.files.users()) {
			if (this.isUsed.test(user)) {
				for (NewerFile file : this.files.neededBy(user)) {
					if (!this.store.has(file)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** Whether the player should now see the screen about the files: some are wanted, and downloads are not declined. */
	boolean shouldAsk() {
		return !this.asked && !this.missing().isEmpty() && (this.wanted || this.lacksFiles())
				&& this.store.downloadChoice().orElse(true);
	}

	/** Whether the player has allowed downloads, for the author's other mods too. */
	boolean isAllowed() {
		return this.store.downloadChoice().orElse(false);
	}

	void setAsked(final boolean asked) {
		this.asked = asked;
	}

	void allow(final boolean allowed) {
		this.store.setDownloadChoice(allowed);
	}

	/** Starts to download the missing files, or returns the download that is running. */
	Download startDownload() {
		if (this.download == null || this.download.isOver()) {
			this.download = Download.start(MojangServer.group(this.missing()), files -> {
				for (Map.Entry<NewerFile, byte[]> file : this.server.download(files).entrySet()) {
					this.store.save(file.getKey(), file.getValue());
				}
			});
		}
		return this.download;
	}
}
