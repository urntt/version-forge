package com.urntt.version.data;

import com.urntt.version.VersionMod;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The data packs of a world, which came with 1.13: folders and zip files in the {@code datapacks} folder of the world with a
 * {@code pack.mcmeta}. What a file is about is part of its path, {@code data/<namespace>/<kind>/<path>}. Later packs in the
 * order of their names replace the files of earlier ones.
 */
public final class DataPacks {
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);
	private static final String FOLDER = "datapacks";
	private static final String MARK = "pack.mcmeta";
	private static final String DATA = "data";
	private static final String ZIP = ".zip";

	private DataPacks() {
	}

	/** All files of a kind, such as {@code advancement}, by their names without {@code suffix}. */
	public static Map<ResourceLocation, String> read(final MinecraftServer server, final String kind, final String suffix) {
		Map<ResourceLocation, String> texts = new LinkedHashMap<>();
		for (File pack : packs(server.getEntityWorld().getSaveHandler().getWorldDirectory())) {
			try {
				if (pack.isDirectory()) {
					readFolder(pack.toPath(), kind, suffix, texts);
				} else {
					readZip(pack, kind, suffix, texts);
				}
			} catch (IOException e) {
				LOGGER.error("Could not read the data pack {}", pack, e);
			}
		}
		return texts;
	}

	/** The packs of a world in their order. */
	static List<File> packs(final File world) {
		File[] files = new File(world, FOLDER).listFiles();
		if (files == null) {
			return Collections.emptyList();
		}
		return Arrays.stream(files).filter(DataPacks::isPack).sorted().collect(Collectors.toList());
	}

	private static boolean isPack(final File file) {
		if (file.isDirectory()) {
			return new File(file, MARK).isFile();
		}
		if (!file.getName().endsWith(ZIP)) {
			return false;
		}
		try (ZipFile zip = new ZipFile(file)) {
			return zip.getEntry(MARK) != null;
		} catch (IOException e) {
			LOGGER.error("Could not open the data pack {}", file, e);
			return false;
		}
	}

	private static void readFolder(final Path pack, final String kind, final String suffix, final Map<ResourceLocation, String> texts)
			throws IOException {
		if (!Files.isDirectory(pack.resolve(DATA))) {
			return;
		}
		try (Stream<Path> files = Files.walk(pack.resolve(DATA))) {
			for (Path file : files.filter(Files::isRegularFile).sorted().collect(Collectors.toList())) {
				ResourceLocation name = name(pack.relativize(file).toString().replace(File.separatorChar, '/'), kind, suffix);
				if (name != null) {
					texts.put(name, new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
				}
			}
		}
	}

	private static void readZip(final File pack, final String kind, final String suffix, final Map<ResourceLocation, String> texts)
			throws IOException {
		try (ZipFile zip = new ZipFile(pack)) {
			for (ZipEntry entry : Collections.list(zip.entries())) {
				ResourceLocation name = entry.isDirectory() ? null : name(entry.getName(), kind, suffix);
				if (name != null) {
					try (InputStream input = zip.getInputStream(entry)) {
						texts.put(name, IOUtils.toString(input, StandardCharsets.UTF_8));
					}
				}
			}
		}
	}

	/** What the file at {@code path} is called, or null if it is something else. Until 1.20, the folder's name was a plural. */
	static ResourceLocation name(final String path, final String kind, final String suffix) {
		String[] parts = path.split("/", 3);
		if (parts.length < 3 || !parts[0].equals(DATA) || !path.endsWith(suffix)) {
			return null;
		}
		for (String folder : new String[] {kind + "/", kind + "s/"}) {
			if (parts[2].startsWith(folder)) {
				return new ResourceLocation(parts[1], parts[2].substring(folder.length(), parts[2].length() - suffix.length()));
			}
		}
		return null;
	}
}
