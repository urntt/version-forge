package com.urntt.version.client.assets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks when the player is asked, that files are kept, and what the game gets of them. */
class NewerAssetsTest {
	private static final int TIMEOUT_MILLIS = 20_000;
	private static final ResourceLocation SOUNDS = new ResourceLocation("version", "sounds.json");
	private static final ResourceLocation SOUND = new ResourceLocation("version", "sounds/entity/player/attack/crit1.ogg");
	private static final ResourceLocation TEXTURE = new ResourceLocation("version", "textures/gui/sprites/hud/air_empty.png");

	@TempDir
	Path directory;
	private FakeMojang mojang;
	private Choices choices = Choices.VANILLA;

	@BeforeEach
	void startServer() throws IOException {
		this.mojang = new FakeMojang();
	}

	@AfterEach
	void stopServer() {
		this.mojang.close();
	}

	/** What the mod creates when the game starts; twice with the same folder is like starting it again. */
	private NewerAssets start(final Path installed) {
		NewerFiles files = this.mojang.files();
		NewerAssets assets = new NewerAssets(files, new NewerFileStore(this.directory, files.minecraftVersion()),
				new LocalMinecraft(files.minecraftVersion(), installed.resolve("assets"), Collections.singletonList(installed)),
				this.mojang.client(), user -> this.choices.get(Features.byId(user).get()) == GameVersion.V26_4_1);
		assets.findLocally();
		return assets;
	}

	private NewerAssets start() {
		return this.start(this.directory.resolve("nothing"));
	}

	private static Download download(final NewerAssets assets) throws InterruptedException {
		Download download = assets.startDownload();
		long deadline = System.currentTimeMillis() + TIMEOUT_MILLIS;
		while (!download.isOver()) {
			assertTrue(System.currentTimeMillis() < deadline, "the download should be over");
			Thread.sleep(5);
		}
		return download;
	}

	@Test
	void nobodyIsAskedWhileEverythingBehavesLikeVanilla() {
		NewerAssets assets = this.start();
		assets.tickInWorld();
		assertFalse(assets.shouldAsk());
		assertEquals(3, assets.missing().size());
	}

	@Test
	void onlyFeaturesThatUseFilesAsk() {
		this.choices = Choices.VANILLA.with(Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
		assertFalse(this.start().shouldAsk());
		this.choices = Choices.VANILLA.with(Features.ATTACK_SOUNDS, GameVersion.V26_4_1);
		NewerAssets assets = this.start();
		assertTrue(assets.shouldAsk());
		assets.setAsked(true);
		assertFalse(assets.shouldAsk(), "a player who puts it off should not be asked again");
		assertTrue(this.start().shouldAsk(), "until the game starts again");
	}

	/** On a server, a feature may follow the newer version only while the player is there. */
	@Test
	void whatAServerWantedIsRemembered() {
		NewerAssets assets = this.start();
		this.choices = Choices.VANILLA.with(Features.AIR_BUBBLES, GameVersion.V26_4_1);
		assets.tickInWorld();
		this.choices = Choices.VANILLA;
		assets.tickInWorld();
		assertTrue(assets.shouldAsk());
	}

	@Test
	void theAnswerIsKept() {
		this.choices = Choices.VANILLA.with(Features.ATTACK_SOUNDS, GameVersion.V26_4_1);
		this.start().allow(false);
		assertFalse(this.start().shouldAsk());
		assertFalse(this.start().isAllowed());
		this.start().allow(true);
		assertTrue(this.start().shouldAsk());
		assertTrue(this.start().isAllowed());
	}

	@Test
	void anUnreadableAnswerCountsAsNone() throws IOException {
		this.choices = Choices.VANILLA.with(Features.ATTACK_SOUNDS, GameVersion.V26_4_1);
		this.start().allow(false);
		for (String broken : new String[] {"", "{", "[]", "{}", "{\"download\": null}"}) {
			Files.write(this.directory.resolve("newer-assets/download.json"), broken.getBytes(StandardCharsets.UTF_8));
			assertTrue(this.start().shouldAsk(), broken);
			assertFalse(this.start().isAllowed(), broken);
		}
	}

	@Test
	void downloadedFilesAreKept() throws IOException, InterruptedException {
		NewerAssets assets = this.start();
		Download download = download(assets);
		assertNull(download.error());
		assertEquals(3, download.done());
		assertEquals(3, download.total());
		assertTrue(assets.missing().isEmpty());
		assertArrayEquals(FakeMojang.TEXTURE, Files.readAllBytes(
				this.directory.resolve("newer-assets/26.4.1/textures/gui/sprites/hud/air_empty.png")));
		int requests = this.mojang.requests.size();
		assertTrue(this.start().missing().isEmpty());
		assertEquals(requests, this.mojang.requests.size(), "nothing should be downloaded again");
	}

	@Test
	void damagedFilesAreMissing() throws IOException, InterruptedException {
		download(this.start());
		Files.write(this.directory.resolve("newer-assets/26.4.1/sounds/entity/player/attack/crit1.ogg"), new byte[] {1});
		assertEquals("[sounds/entity/player/attack/crit1.ogg]", this.start().missing().toString());
	}

	@Test
	void aFailedDownloadGoesOnWithTheRest() throws InterruptedException {
		NewerAssets assets = this.start();
		this.mojang.status = 503;
		Download failed = download(assets);
		assertNotNull(failed.error());
		assertEquals(3, assets.missing().size());
		this.mojang.status = 0;
		assertNull(download(assets).error());
		assertTrue(assets.missing().isEmpty());
	}

	@Test
	void anInstalledReleaseMakesTheDownloadNeedless() throws IOException {
		Path installed = this.directory.resolve("installed");
		for (byte[] sound : new byte[][] {FakeMojang.FIRST_SOUND, FakeMojang.SECOND_SOUND}) {
			String hash = Hashes.sha1(sound);
			Files.createDirectories(installed.resolve("assets/objects/" + hash.substring(0, 2)));
			Files.write(installed.resolve("assets/objects/" + hash.substring(0, 2) + "/" + hash), sound);
		}
		Files.createDirectories(installed.resolve("versions/26.4.1"));
		Files.write(installed.resolve("versions/26.4.1/26.4.1.jar"), this.mojang.jar);
		this.choices = Choices.VANILLA.with(Features.ATTACK_SOUNDS, GameVersion.V26_4_1);
		NewerAssets assets = this.start(installed);
		assertTrue(assets.missing().isEmpty());
		assertFalse(assets.shouldAsk());
		assertTrue(this.mojang.requests.isEmpty());
	}

	/** Half of an event's sounds would mix two versions, so the event only changes with all of them. */
	@Test
	void theGameGetsCompleteEventsOnly() throws IOException, InterruptedException {
		NewerAssetPack without = new NewerAssetPack(this.start());
		assertEquals("{}", read(without, SOUNDS).toString());
		assertFalse(without.resourceExists(TEXTURE));

		download(this.start());
		Path sound = this.directory.resolve("newer-assets/26.4.1/sounds/entity/player/attack/crit2.ogg");
		byte[] content = Files.readAllBytes(sound);
		Files.delete(sound);
		NewerAssetPack half = new NewerAssetPack(this.start());
		assertEquals("{}", read(half, SOUNDS).toString());
		assertTrue(half.resourceExists(TEXTURE));

		Files.write(sound, content);
		NewerAssetPack complete = new NewerAssetPack(this.start());
		assertEquals("{\"replace\":true,\"category\":\"player\",\"sounds\":[\"entity/player/attack/crit1\","
				+ "{\"name\":\"entity/player/attack/crit2\",\"volume\":0.7}]}", read(complete, SOUNDS).get(FakeMojang.EVENT).toString());
		assertArrayEquals(FakeMojang.TEXTURE, IOUtils.toByteArray(complete.getInputStream(TEXTURE)));
		assertFalse(complete.resourceExists(new ResourceLocation("minecraft", TEXTURE.getResourcePath())));
	}

	/** The game interrupts the thread that reads its sounds whenever there is another one to play. */
	@Test
	void anInterruptDoesNotStopTheReading() throws IOException, InterruptedException {
		download(this.start());
		NewerAssetPack pack = new NewerAssetPack(this.start());
		for (ResourceLocation location : new ResourceLocation[] {SOUND, TEXTURE}) {
			byte[] expected = location == SOUND ? FakeMojang.FIRST_SOUND : FakeMojang.TEXTURE;
			Thread.currentThread().interrupt();
			try (InputStream stream = pack.getInputStream(location)) {
				assertArrayEquals(expected, IOUtils.toByteArray(stream), location.toString());
			} finally {
				assertTrue(Thread.interrupted(), "the interrupt is not for the file, so it should stay");
			}
		}
	}

	private static JsonObject read(final NewerAssetPack pack, final ResourceLocation location) throws IOException {
		return new JsonParser().parse(IOUtils.toString(pack.getInputStream(location), StandardCharsets.UTF_8)).getAsJsonObject();
	}
}
