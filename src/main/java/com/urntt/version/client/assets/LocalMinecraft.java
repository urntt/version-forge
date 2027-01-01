package com.urntt.version.client.assets;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.apache.commons.io.IOUtils;

/**
 * The player's own copy of the newer Minecraft release, if a launcher has installed it on this computer. Launchers keep
 * every version's sounds together by their hash, and the textures in the version's jar.
 */
final class LocalMinecraft {
	private final List<Path> objects = new ArrayList<>();
	private final List<Path> jars = new ArrayList<>();

	/**
	 * @param version the release, for example 26.4.1
	 * @param assets the folder with the sounds that the launcher started this game with
	 * @param folders the folders launchers may keep their files in
	 */
	LocalMinecraft(final String version, final Path assets, final Iterable<Path> folders) {
		this.objects.add(assets.resolve("objects"));
		for (Path folder : folders) {
			this.objects.add(folder.resolve("assets").resolve("objects"));
			// The official launcher, and then Prism Launcher and MultiMC.
			this.jars.add(folder.resolve("versions").resolve(version).resolve(version + ".jar"));
			this.jars.add(folder.resolve("libraries/com/mojang/minecraft").resolve(version).resolve("minecraft-" + version + "-client.jar"));
		}
	}

	/**
	 * Where launchers may keep their files: beside the folder with the sounds, in this game's folder, and where the
	 * official launcher keeps them on this system.
	 */
	static Set<Path> folders(final Path game, final Path assets, final Path home, final String system, final String appData) {
		Set<Path> folders = new LinkedHashSet<>();
		Path beside = assets.toAbsolutePath().normalize().getParent();
		if (beside != null) {
			folders.add(beside);
		}
		folders.add(game.toAbsolutePath().normalize());
		String name = system.toLowerCase(Locale.ROOT);
		if (name.contains("win")) {
			if (appData != null) {
				folders.add(game.getFileSystem().getPath(appData, ".minecraft"));
			}
		} else if (name.contains("mac")) {
			folders.add(home.resolve("Library/Application Support/minecraft"));
		} else {
			folders.add(home.resolve(".minecraft"));
		}
		return folders;
	}

	/** The content of {@code file} from the first place that has exactly this file. */
	Optional<byte[]> find(final NewerFile file) {
		for (Path place : file.isInJar() ? this.jars : this.objects) {
			try {
				byte[] content = file.isInJar() ? readEntry(place, file.jarEntry()) : readFile(place.resolve(file.object()));
				if (content != null && file.matches(content)) {
					return Optional.of(content);
				}
			} catch (IOException e) {
				// A launcher may be writing it right now; the file counts as not there.
				continue;
			}
		}
		return Optional.empty();
	}

	/** Whether {@code file} seems to be there, without reading it. */
	boolean mayHave(final NewerFile file) {
		return (file.isInJar() ? this.jars.stream() : this.objects.stream().map(place -> place.resolve(file.object()))).anyMatch(Files::isRegularFile);
	}

	private static byte[] readFile(final Path path) throws IOException {
		return Files.isRegularFile(path) ? Files.readAllBytes(path) : null;
	}

	private static byte[] readEntry(final Path jar, final String name) throws IOException {
		if (!Files.isRegularFile(jar)) {
			return null;
		}
		try (ZipFile zip = new ZipFile(jar.toFile())) {
			ZipEntry entry = zip.getEntry(name);
			if (entry == null) {
				return null;
			}
			try (InputStream stream = zip.getInputStream(entry)) {
				return IOUtils.toByteArray(stream);
			}
		}
	}
}
