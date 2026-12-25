package com.urntt.version.client.assets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks that only exactly the wanted files are accepted, and that only their bytes are asked for. */
class MojangServerTest {
	private FakeMojang mojang;
	private List<NewerFile> files;

	@BeforeEach
	void start() throws IOException {
		this.mojang = new FakeMojang();
		this.files = this.mojang.files().all().stream().collect(Collectors.toList());
	}

	@AfterEach
	void stop() {
		this.mojang.close();
	}

	private byte[] download(final NewerFile file) throws IOException {
		return this.mojang.client().download(Collections.singletonList(file)).get(file);
	}

	@Test
	void soundsComeByTheirHash() throws IOException {
		assertArrayEquals(FakeMojang.FIRST_SOUND, this.download(this.files.get(0)));
		assertArrayEquals(FakeMojang.SECOND_SOUND, this.download(this.files.get(1)));
		assertEquals("/objects/" + this.files.get(0).object(), this.mojang.requests.get(0));
	}

	@Test
	void onlyTheTexturesPartOfTheJarIsDownloaded() throws IOException {
		NewerFile texture = this.files.get(2);
		assertArrayEquals(FakeMojang.TEXTURE, this.download(texture));
		assertEquals("[/client.jar bytes=" + texture.offset() + "-" + (texture.offset() + texture.compressed() - 1) + "]",
				this.mojang.requests.toString());
		assertTrue(texture.compressed() < this.mojang.jar.length / 2, "the test's jar should have more than the texture");
	}

	/** One request gets what is close together in the jar, and what lies between; everything else comes on its own. */
	@Test
	void neighborsComeTogether() throws IOException {
		NewerFile near = this.mojang.texture(FakeMojang.NEAR, FakeMojang.NEAR_TEXTURE);
		NewerFile far = this.mojang.texture(FakeMojang.FAR, FakeMojang.FAR_TEXTURE);
		NewerFile texture = this.files.get(2);
		List<List<NewerFile>> groups = MojangServer.group(Arrays.asList(far, this.files.get(0), near, texture, this.files.get(1)));
		assertEquals(Arrays.asList(Collections.singletonList(this.files.get(0)), Collections.singletonList(this.files.get(1)),
				Arrays.asList(texture, near), Collections.singletonList(far)), groups);
		Map<NewerFile, byte[]> both = this.mojang.client().download(groups.get(2));
		assertEquals(2, both.size());
		assertArrayEquals(FakeMojang.TEXTURE, both.get(texture));
		assertArrayEquals(FakeMojang.NEAR_TEXTURE, both.get(near));
		assertEquals("[/client.jar bytes=" + texture.offset() + "-" + (near.offset() + near.compressed() - 1) + "]", this.mojang.requests.toString());
		this.mojang.damaged = true;
		assertThrows(IOException.class, () -> this.mojang.client().download(groups.get(2)));
	}

	@Test
	void damagedFilesAreRefused() {
		this.mojang.damaged = true;
		for (NewerFile file : this.files) {
			assertThrows(IOException.class, () -> this.download(file), file.path());
		}
	}

	/** A server that ignores the range would send all of the jar. */
	@Test
	void otherAnswersAreRefused() {
		this.mojang.status = 200;
		IOException wholeJar = assertThrows(IOException.class, () -> this.download(this.files.get(2)));
		assertEquals("The server 127.0.0.1 answered with the status 200", wholeJar.getMessage());
		this.mojang.status = 404;
		assertThrows(IOException.class, () -> this.download(this.files.get(0)));
	}
}
