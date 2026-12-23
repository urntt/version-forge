package com.urntt.version.client.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.client.config.ConfigMode;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.client.config.VersionValues;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks the configuration modes while OneConfig is installed, with a stand-in for its integration. */
class OneConfigModeTest {
	@TempDir
	Path directory;

	private final FakeOneConfig oneConfig = new FakeOneConfig();
	private final AtomicInteger opened = new AtomicInteger();
	private Path path;
	private VersionConfig config;

	@BeforeEach
	void setUp() {
		OneConfigBridge.register(this.oneConfig, this.opened::incrementAndGet);
		this.path = this.directory.resolve("version.json");
		this.config = VersionConfig.load(this.path);
	}

	@AfterEach
	void tearDown() {
		OneConfigBridge.clear();
	}

	@Test
	void oneConfigAppliesUntilAModeIsChosen() {
		assertNull(this.config.storedMode());
		assertEquals(ConfigMode.ONECONFIG, this.config.mode());
		assertSame(this.oneConfig, this.config.effective());
		assertEquals(Optional.of(this.oneConfig), this.config.editable());
		assertEquals(VersionValues.ONECONFIG_DEFAULTS, VersionValues.copyOf(this.config.effective()));
	}

	@Test
	void chosenModesApplyWhileOneConfigIsInstalled() {
		this.config.setMode(ConfigMode.CUSTOM);
		assertSame(this.config, this.config.effective());
		assertEquals(Optional.of(this.config), this.config.editable());

		this.config.setMode(ConfigMode.DISABLED);
		assertEquals(VersionValues.DISABLED, VersionValues.copyOf(this.config.effective()));
		assertFalse(this.config.editable().isPresent());

		this.config.setMode(ConfigMode.ONECONFIG);
		assertSame(this.oneConfig, this.config.effective());
	}

	@Test
	void oneConfigModeFallsBackWithoutOneConfigAndIsKept() {
		this.config.setMode(ConfigMode.ONECONFIG);
		OneConfigBridge.clear();
		VersionConfig reloaded = VersionConfig.load(this.path);
		assertEquals(ConfigMode.CUSTOM, reloaded.mode());
		assertSame(reloaded, reloaded.effective());
		assertEquals(ConfigMode.ONECONFIG, reloaded.storedMode(), "the choice should be kept until the player changes it");
		reloaded.setEnabled(false);
		assertEquals(ConfigMode.ONECONFIG, VersionConfig.load(this.path).storedMode());
	}

	@Test
	void openingThePageRunsTheIntegration() {
		assertTrue(OneConfigBridge.isAvailable());
		OneConfigBridge.openPage();
		assertEquals(1, this.opened.get());
		OneConfigBridge.clear();
		OneConfigBridge.openPage();
		assertEquals(1, this.opened.get(), "without OneConfig, there is no page to open");
	}
}
