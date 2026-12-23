package com.urntt.version.client.assets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks that the files of an installed copy of the newer release are found where launchers keep them. */
class LocalMinecraftTest {
	@TempDir
	Path directory;
	private FakeMojang mojang;
	private List<NewerFile> files;

	@BeforeEach
	void start() throws IOException {
		this.mojang = new FakeMojang();
		this.files = new ArrayList<>(this.mojang.files().all());
	}

	@AfterEach
	void stop() {
		this.mojang.close();
	}

	private LocalMinecraft local(final Path... folders) {
		return new LocalMinecraft(FakeMojang.VERSION, this.directory.resolve("launcher/assets"), Arrays.asList(folders));
	}

	@Test
	void nothingIsFoundWithoutTheRelease() {
		for (NewerFile file : this.files) {
			assertFalse(this.local(this.directory).find(file).isPresent(), file.path());
		}
	}

	@Test
	void soundsAreFoundAmongThoseOfThisVersion() throws IOException {
		write(this.directory.resolve("launcher/assets/objects").resolve(this.files.get(0).object()), FakeMojang.FIRST_SOUND);
		assertArrayEquals(FakeMojang.FIRST_SOUND, this.local().find(this.files.get(0)).get());
		assertFalse(this.local().find(this.files.get(1)).isPresent());
	}

	@Test
	void theOfficialLaunchersAndPrismLaunchersJarsAreRead() throws IOException {
		for (String jar : Arrays.asList("versions/26.4.1/26.4.1.jar",
				"libraries/com/mojang/minecraft/26.4.1/minecraft-26.4.1-client.jar")) {
			Path folder = Files.createTempDirectory(this.directory, "launcher");
			write(folder.resolve(jar), this.mojang.jar);
			assertArrayEquals(FakeMojang.TEXTURE, this.local(folder).find(this.files.get(2)).get(), jar);
		}
	}

	@Test
	void damagedFilesDoNotCount() throws IOException {
		write(this.directory.resolve("launcher/assets/objects").resolve(this.files.get(0).object()), FakeMojang.SECOND_SOUND);
		write(this.directory.resolve("versions/26.4.1/26.4.1.jar"), FakeMojang.FIRST_SOUND);
		assertFalse(this.local().find(this.files.get(0)).isPresent());
		assertFalse(this.local(this.directory).find(this.files.get(2)).isPresent());
	}

	@Test
	void everySystemsLauncherFolderIsKnown() {
		Path game = this.directory.resolve("instance");
		Path assets = this.directory.resolve("launcher/assets");
		Path home = this.directory.resolve("home");
		String appData = this.directory.resolve("AppData").toString();
		assertEquals(Arrays.asList(this.directory.resolve("launcher"), game, this.directory.resolve("AppData/.minecraft")),
				new ArrayList<>(LocalMinecraft.folders(game, assets, home, "Windows 11", appData)));
		assertEquals(Arrays.asList(this.directory.resolve("launcher"), game, home.resolve("Library/Application Support/minecraft")),
				new ArrayList<>(LocalMinecraft.folders(game, assets, home, "Mac OS X", null)));
		assertEquals(Arrays.asList(this.directory.resolve("launcher"), game, home.resolve(".minecraft")),
				new ArrayList<>(LocalMinecraft.folders(game, assets, home, "Linux", null)));
	}

	private static void write(final Path path, final byte[] content) throws IOException {
		Files.createDirectories(path.getParent());
		Files.write(path, content);
	}
}
