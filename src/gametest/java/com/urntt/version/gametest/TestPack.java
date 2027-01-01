package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.check;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.ResourcePackRepository;

/** A resource pack of the player's. */
final class TestPack {
	private static final String NAME = "version-test-pack";

	private TestPack() {
	}

	/** Lets the player choose a pack with {@code files}, by their paths in it. */
	static void choose(final ClientGameTestContext context, final Map<String, byte[]> files) {
		context.runOnClient(client -> {
			ResourcePackRepository packs = client.getResourcePackRepository();
			Path directory = packs.getDirResourcepacks().toPath().resolve(NAME);
			try {
				write(directory.resolve("pack.mcmeta"), "{\"pack\": {\"pack_format\": 1, \"description\": \"test\"}}".getBytes(StandardCharsets.UTF_8));
				for (Map.Entry<String, byte[]> file : files.entrySet()) {
					write(directory.resolve(file.getKey()), file.getValue());
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			packs.updateRepositoryEntriesAll();
			List<ResourcePackRepository.Entry> chosen = new ArrayList<>(packs.getRepositoryEntriesAll());
			chosen.removeIf(entry -> !entry.getResourcePackName().equals(NAME));
			check(chosen.size() == 1, "the game should find the resource pack");
			packs.setRepositories(chosen);
			client.refreshResources();
		});
	}

	private static void write(final Path file, final byte[] content) throws IOException {
		Files.createDirectories(file.getParent());
		Files.write(file, content);
	}

	static void removeAll(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.getResourcePackRepository().setRepositories(Collections.emptyList());
			client.refreshResources();
		});
	}
}
