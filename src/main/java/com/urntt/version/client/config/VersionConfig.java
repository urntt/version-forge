package com.urntt.version.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.urntt.version.VersionMod;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.option.OptionValues;
import com.urntt.version.client.sound.SoundOutput;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The mod's own settings and the configuration mode, persisted as JSON. Every change is written to disk immediately
 * and then reported to the change listener.
 */
public final class VersionConfig implements EditableSettings {
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);
	/** What the file calls whether the game starts in black, which {@code DarkStart} reads before there are mods. */
	public static final String DARK_START = "darkStart";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path path;
	private final Settings settings;
	/** The chosen versions, rebuilt on every change: every frame asks for them many times. */
	private Choices choices;
	/** The options' values, rebuilt like {@link #choices}. */
	private OptionValues options;
	/** The scene rules, rebuilt like {@link #choices}. */
	private SceneRules sceneRules;
	private Runnable changeListener = () -> {
	};

	private VersionConfig(final Path path, final Settings settings) {
		this.path = path;
		this.settings = settings;
		this.choices = readChoices(settings);
		this.options = OptionValues.fromIds(settings.options);
		this.sceneRules = readSceneRules(settings);
	}

	/** Returns the location of the config file in Forge's config directory. */
	public static Path pathIn(final File configDirectory) {
		return configDirectory.toPath().resolve(VersionMod.MOD_ID + ".json");
	}

	/**
	 * Loads the configuration from {@code path}. A missing file is created with the defaults. A readable file is
	 * rewritten with any settings it lacks. An unreadable file falls back to the defaults and is left untouched
	 * until the next change is saved.
	 */
	public static VersionConfig load(final Path path) {
		if (Files.notExists(path)) {
			VersionConfig config = new VersionConfig(path, Settings.defaults());
			config.write();
			return config;
		}

		Settings settings;
		try {
			settings = GSON.fromJson(new String(Files.readAllBytes(path), StandardCharsets.UTF_8), Settings.class);
		} catch (IOException | JsonParseException e) {
			LOGGER.warn("Failed to read config file {}, using defaults", path, e);
			return new VersionConfig(path, Settings.defaults());
		}

		if (settings == null) {
			settings = Settings.defaults();
		}
		settings.normalize();
		VersionConfig config = new VersionConfig(path, settings);
		config.write();
		return config;
	}

	/** The device the sounds go to, or {@link SoundOutput#DEFAULT}. It belongs to the computer, so it is the same in every mode. */
	public String soundDevice() {
		return this.settings.soundDevice == null ? SoundOutput.DEFAULT : this.settings.soundDevice;
	}

	public void setSoundDevice(final String device) {
		this.settings.soundDevice = device;
		this.write();
	}

	/** Writes down for the next start whether the game shows a black screen first, as the setting may be in another file. */
	public void setDarkStart(final boolean isDark) {
		if (this.settings.darkStart != isDark) {
			this.settings.darkStart = isDark;
			this.write();
		}
	}

	/** Sets what runs after every saved change. */
	public void setChangeListener(final Runnable listener) {
		this.changeListener = listener;
	}

	/**
	 * The mode the player chose, which may name OneConfig even while OneConfig is not installed, or {@code null} until
	 * the player chooses one.
	 */
	public ConfigMode storedMode() {
		return this.settings.mode;
	}

	/**
	 * The mode that applies. Until the player chooses one, OneConfig manages the mod while it is available. OneConfig
	 * mode falls back to the custom settings while OneConfig is not available.
	 */
	public ConfigMode mode() {
		boolean oneConfig = OneConfigBridge.isAvailable();
		ConfigMode mode = this.settings.mode;
		if (mode == null) {
			return oneConfig ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
		}
		return mode == ConfigMode.ONECONFIG && !oneConfig ? ConfigMode.CUSTOM : mode;
	}

	public void setMode(final ConfigMode mode) {
		this.settings.mode = mode;
		this.save();
	}

	/** The settings that apply in the current {@link #mode()}. */
	public VersionSettings effective() {
		return this.mode() == ConfigMode.DISABLED ? VersionValues.DISABLED : this.ownOrOneConfig();
	}

	/**
	 * The settings the toggle key binding and the reset rules change: none in disabled mode, OneConfig's in OneConfig
	 * mode, and these otherwise.
	 */
	public Optional<EditableSettings> editable() {
		return this.mode() == ConfigMode.DISABLED ? Optional.<EditableSettings>empty() : Optional.of(this.ownOrOneConfig());
	}

	private EditableSettings ownOrOneConfig() {
		return this.mode() == ConfigMode.ONECONFIG ? OneConfigBridge.settings().get() : this;
	}

	@Override
	public boolean enabled() {
		return this.settings.enabled;
	}

	@Override
	public void setEnabled(final boolean enabled) {
		this.settings.enabled = enabled;
		this.save();
	}

	@Override
	public Choices choices() {
		return this.choices;
	}

	private static Choices readChoices(final Settings settings) {
		Map<Feature, GameVersion> versions = new LinkedHashMap<>();
		for (Feature feature : Features.ALL) {
			String id = settings.features.get(feature.id()).version;
			Optional<GameVersion> version = id == null ? Optional.<GameVersion>empty() : GameVersion.byId(id);
			if (version.isPresent()) {
				versions.put(feature, version.get());
			}
		}
		return Choices.of(versions);
	}

	@Override
	public OptionValues options() {
		return this.options;
	}

	public boolean isRecipeBookOpen() {
		return this.settings.recipeBookOpen;
	}

	/** Whether the recipe book only lists what the player has enough for. */
	public boolean isRecipeBookFiltering() {
		return this.settings.recipeBookFiltering;
	}

	/** Remembers how the player left the recipe book, which is no setting that anything else has to hear of. */
	public void setRecipeBook(final boolean isOpen, final boolean isFiltering) {
		this.settings.recipeBookOpen = isOpen;
		this.settings.recipeBookFiltering = isFiltering;
		this.write();
	}

	public void setOption(final NewerOption option, final int value) {
		this.settings.options.put(option.id(), option.limit(value));
		this.save();
	}

	@Override
	public boolean followsServer(final Feature feature) {
		Boolean followServer = this.settings.features.get(feature.id()).followServer;
		return followServer == null || followServer;
	}

	public void setVersion(final Feature feature, final GameVersion version) {
		this.settings.features.get(feature.id()).version = version.id();
		this.save();
	}

	public void setFollowServer(final Feature feature, final boolean followServer) {
		this.settings.features.get(feature.id()).followServer = followServer;
		this.save();
	}

	/** Sets every feature to how {@code version} behaved, as {@link Choices#preset} chooses it. */
	public void applyPreset(final GameVersion version) {
		Choices preset = Choices.preset(version);
		for (Feature feature : Features.ALL) {
			this.settings.features.get(feature.id()).version = preset.get(feature).id();
		}
		this.save();
	}

	@Override
	public SceneRules sceneRules() {
		return this.sceneRules;
	}

	private static SceneRules readSceneRules(final Settings s) {
		return new SceneRules(s.singleplayerDefault, s.multiplayerDefault, s.resetOnWorldExit, s.resetOnGameExit,
				s.multiplayerMode, s.servers);
	}

	public void setSingleplayerDefault(final boolean singleplayerDefault) {
		this.settings.singleplayerDefault = singleplayerDefault;
		this.save();
	}

	public void setMultiplayerDefault(final boolean multiplayerDefault) {
		this.settings.multiplayerDefault = multiplayerDefault;
		this.save();
	}

	public void setResetOnWorldExit(final boolean resetOnWorldExit) {
		this.settings.resetOnWorldExit = resetOnWorldExit;
		this.save();
	}

	public void setResetOnGameExit(final boolean resetOnGameExit) {
		this.settings.resetOnGameExit = resetOnGameExit;
		this.save();
	}

	public MultiplayerMode multiplayerMode() {
		return this.settings.multiplayerMode;
	}

	public void setMultiplayerMode(final MultiplayerMode multiplayerMode) {
		this.settings.multiplayerMode = multiplayerMode;
		this.save();
	}

	/** The server list used by the whitelist and blacklist modes. */
	public List<String> servers() {
		return Collections.unmodifiableList(new ArrayList<>(this.settings.servers));
	}

	public void setServers(final List<String> servers) {
		this.settings.servers = new ArrayList<>(servers);
		this.settings.normalize();
		this.save();
	}

	private void save() {
		this.choices = readChoices(this.settings);
		this.options = OptionValues.fromIds(this.settings.options);
		this.sceneRules = readSceneRules(this.settings);
		this.write();
		this.changeListener.run();
	}

	private void write() {
		try {
			Files.createDirectories(this.path.getParent());
			Files.write(this.path, GSON.toJson(this.settings).getBytes(StandardCharsets.UTF_8));
		} catch (IOException e) {
			LOGGER.error("Failed to write config file {}", this.path, e);
		}
	}

	/**
	 * The serialized form. Field initializers are the defaults, which also apply to keys missing from the file.
	 */
	private static final class Settings {
		/** Missing until the player chooses a mode. */
		private ConfigMode mode;
		private boolean enabled = VersionValues.DEFAULTS.enabled();
		/**
		 * Each feature's setting by id. Features the mod no longer has are kept, so that their settings survive a
		 * downgrade.
		 */
		private Map<String, FeatureSetting> features = new LinkedHashMap<>();
		/** Each option's value by id, of which those the mod no longer has are kept, too. */
		private Map<String, Integer> options = new LinkedHashMap<>();
		private String soundDevice;
		private boolean darkStart;
		private boolean recipeBookOpen;
		private boolean recipeBookFiltering;
		private boolean singleplayerDefault = SceneRules.DEFAULTS.singleplayerDefault();
		private boolean multiplayerDefault = SceneRules.DEFAULTS.multiplayerDefault();
		private boolean resetOnWorldExit = SceneRules.DEFAULTS.resetOnWorldExit();
		private boolean resetOnGameExit = SceneRules.DEFAULTS.resetOnGameExit();
		private MultiplayerMode multiplayerMode = SceneRules.DEFAULTS.multiplayerMode();
		private List<String> servers = new ArrayList<>(SceneRules.DEFAULTS.servers());

		/** The defaults, listing every feature. */
		private static Settings defaults() {
			Settings settings = new Settings();
			settings.normalize();
			return settings;
		}

		/**
		 * Replaces values Gson could not map (unknown multiplayer modes, missing maps and lists), lists every feature and
		 * option, and tidies the server list. An unknown version stays in the file and counts as vanilla, and an unknown mode counts as
		 * not chosen.
		 */
		private void normalize() {
			if (this.multiplayerMode == null) {
				this.multiplayerMode = SceneRules.DEFAULTS.multiplayerMode();
			}
			Map<String, FeatureSetting> features = new LinkedHashMap<>();
			if (this.features != null) {
				for (Map.Entry<String, FeatureSetting> entry : this.features.entrySet()) {
					if (entry.getKey() != null && entry.getValue() != null) {
						features.put(entry.getKey(), entry.getValue());
					}
				}
			}
			for (Feature feature : Features.ALL) {
				if (!features.containsKey(feature.id())) {
					features.put(feature.id(), new FeatureSetting());
				}
			}
			this.features = features;
			Map<String, Integer> options = new LinkedHashMap<>(VersionValues.DEFAULTS.options().toIds());
			if (this.options != null) {
				for (Map.Entry<String, Integer> entry : this.options.entrySet()) {
					if (entry.getKey() != null && entry.getValue() != null) {
						options.put(entry.getKey(), entry.getValue());
					}
				}
			}
			this.options = options;
			List<String> entries = new ArrayList<>();
			if (this.servers != null) {
				for (String entry : this.servers) {
					if (entry != null && !entry.trim().isEmpty()) {
						entries.add(entry.trim());
					}
				}
			}
			this.servers = entries;
		}
	}

	/** One feature's setting. Field initializers are the defaults. */
	private static final class FeatureSetting {
		private String version = GameVersion.VANILLA.id();
		private Boolean followServer = true;
	}
}
