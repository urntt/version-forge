package com.urntt.version.client.compat.oneconfig;

import cc.polyfrost.oneconfig.config.Config;
import cc.polyfrost.oneconfig.config.core.ConfigUtils;
import cc.polyfrost.oneconfig.config.data.Mod;
import cc.polyfrost.oneconfig.config.data.ModType;
import cc.polyfrost.oneconfig.config.elements.BasicOption;
import cc.polyfrost.oneconfig.config.elements.OptionSubcategory;
import cc.polyfrost.oneconfig.gui.elements.config.ConfigButton;
import cc.polyfrost.oneconfig.utils.gui.GuiUtils;
import com.urntt.version.VersionMod;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.config.EditableSettings;
import com.urntt.version.client.config.SceneRules;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.config.VersionConfigScreen;
import com.urntt.version.client.config.VersionValues;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.option.OptionValues;
import com.urntt.version.feature.Category;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * The settings OneConfig manages in OneConfig mode, and the mod's page in OneConfig 0.2.2, which is built from the
 * feature registry instead of annotated fields. The main toggle is the switch on the mod's card in OneConfig's mod list
 * and is off by default. There are no scene rules; OneConfig's profiles take their place, so once the toggle is on, the
 * features apply in singleplayer and on every server.
 */
public final class VersionOneConfig extends Config implements EditableSettings {
	// OneConfig's Gson only leaves out transient fields, so every field that is no setting is transient, the constants
	// included.

	/** The mod icon, as named in {@code mcmod.info}, as a resource path for OneConfig's mod card. */
	private static final transient String ICON_PATH = "/assets/" + VersionMod.MOD_ID + "/icon.png";

	/** Each feature's version, both by their ids, so that saved settings keep their meaning when features are added. */
	private Map<String, String> versions = new LinkedHashMap<>();
	/** Whether each feature that servers suggest a version for follows them, by the feature's id. */
	private Map<String, Boolean> followServer = new LinkedHashMap<>();
	/** The value of each option 1.8.9 lacks, by its id. */
	private Map<String, Integer> options = new LinkedHashMap<>();

	private final transient Runnable changeListener;
	/** The chosen versions, rebuilt on every change: every frame asks for them many times. */
	private transient volatile Choices choices = VersionValues.ONECONFIG_DEFAULTS.choices();
	/** The options' values, rebuilt like {@link #choices}. */
	private transient volatile OptionValues optionValues = VersionValues.ONECONFIG_DEFAULTS.options();

	VersionOneConfig(final Runnable changeListener) {
		// The card's switch is OneConfig's own "enabled" field, so the mod's main toggle is that field.
		super(new Mod(VersionMod.MOD_ID, ModType.UTIL_QOL, ICON_PATH), OneConfigBridge.CONFIG_FILE_NAME,
				VersionValues.ONECONFIG_DEFAULTS.enabled(), true);
		this.changeListener = changeListener;
		this.normalize();
		this.initialize();
		new PageBuilder().build();
	}

	/** OneConfig calls this at the start and whenever another of its profiles takes effect. */
	@Override
	public void load() {
		super.load();
		this.normalize();
		this.changed();
	}

	/** OneConfig calls this after the card's switch has changed {@link #enabled}, and when its page closes. */
	@Override
	public void save() {
		super.save();
		this.changed();
	}

	private void changed() {
		this.choices = Choices.fromIds(this.versions);
		this.optionValues = OptionValues.fromIds(this.options);
		this.changeListener.run();
	}

	/** Lists every feature and option. Those the mod no longer has are kept, so that their settings survive a downgrade. */
	private void normalize() {
		Map<String, String> versions = new LinkedHashMap<>();
		Map<String, Boolean> followServer = new LinkedHashMap<>();
		for (Feature feature : Features.ALL) {
			versions.put(feature.id(), VersionValues.ONECONFIG_DEFAULTS.choices().get(feature).id());
			if (feature.kind().isSuggested()) {
				followServer.put(feature.id(), VersionValues.ONECONFIG_DEFAULTS.followsServer(feature));
			}
		}
		Map<String, Integer> options = new LinkedHashMap<>(VersionValues.ONECONFIG_DEFAULTS.options().toIds());
		putPresent(versions, this.versions);
		putPresent(options, this.options);
		putPresent(followServer, this.followServer);
		this.versions = versions;
		this.followServer = followServer;
		this.options = options;
	}

	private static <T> void putPresent(final Map<String, T> target, final Map<String, T> source) {
		if (source == null) {
			return;
		}
		for (Map.Entry<String, T> entry : source.entrySet()) {
			if (entry.getValue() != null) {
				target.put(entry.getKey(), entry.getValue());
			}
		}
	}

	@Override
	public boolean enabled() {
		return this.enabled;
	}

	@Override
	public void setEnabled(final boolean enabled) {
		this.enabled = enabled;
		this.save();
	}

	@Override
	public Choices choices() {
		return this.choices;
	}

	private void setVersion(final Feature feature, final GameVersion version) {
		this.versions.put(feature.id(), version.id());
		this.save();
	}

	/** Sets every feature to how {@code version} behaved, as {@link Choices#preset} chooses it. */
	private void applyPreset(final GameVersion version) {
		this.versions.putAll(Choices.preset(version).toIds());
		this.save();
	}

	@Override
	public boolean followsServer(final Feature feature) {
		return !Boolean.FALSE.equals(this.followServer.get(feature.id()));
	}

	private void setFollowServer(final Feature feature, final boolean followServer) {
		this.followServer.put(feature.id(), followServer);
		this.save();
	}

	@Override
	public OptionValues options() {
		return this.optionValues;
	}

	private void setOption(final NewerOption option, final int value) {
		this.options.put(option.id(), option.limit(value));
		this.save();
	}

	/** OneConfig has no scene rules; its profiles take their place. */
	@Override
	public SceneRules sceneRules() {
		return VersionValues.ONECONFIG_DEFAULTS.sceneRules();
	}

	/**
	 * Adds the options to the page: a tab with the main toggle, the presets, and buttons for the mod's screens, and a tab
	 * for each category and for the options 1.8.9 lacks. The features servers suggest versions for come first there, because each shares its row with its
	 * "follow server" setting, which only works out while options of half a row come in pairs.
	 */
	private final class PageBuilder {
		private final BundledEnglish english = new BundledEnglish();

		private void build() {
			Section general = new Section(SettingKeys.ONECONFIG_GENERAL, null);
			general.add(new BoundOptions.Switch(general.place(SettingKeys.ENABLED, SettingKeys.ENABLED + SettingKeys.DESCRIPTION),
					VersionOneConfig.this::enabled, VersionOneConfig.this::setEnabled));
			general.addButton(SettingKeys.TITLE, SettingKeys.ONECONFIG_SCREEN_DESCRIPTION, this.english.text(SettingKeys.ONECONFIG_OPEN),
					() -> GuiUtils.displayScreen(new VersionConfigScreen(null)));
			for (GameVersion version : GameVersion.NEWEST_FIRST) {
				general.addButton(SettingKeys.ONECONFIG_PRESET, SettingKeys.ONECONFIG_PRESET + SettingKeys.DESCRIPTION, version.id(),
						() -> VersionOneConfig.this.applyPreset(version));
			}
			general.addButton(SettingKeys.SECTION_NEWER_ASSETS, SettingKeys.NEWER_ASSETS + SettingKeys.DESCRIPTION,
					this.english.text(SettingKeys.ONECONFIG_OPEN),
					() -> GuiUtils.displayScreen(ClientProxy.newerAssets().screen(null)));

			for (Category category : Category.values()) {
				this.addFeatures(category, SettingKeys.ONECONFIG_SUGGESTED, true);
				this.addFeatures(category, SettingKeys.ONECONFIG_OTHERS, false);
			}
			this.addNewerOptions();
		}

		/** Adds the features of {@code category} that servers do or do not suggest versions for, if there are any. */
		private void addFeatures(final Category category, final String headerKey, final boolean suggested) {
			Section section = null;
			for (Feature feature : Features.ALL) {
				if (feature.category() == category && feature.kind().isSuggested() == suggested) {
					if (section == null) {
						section = new Section(category.nameKey(), headerKey);
					}
					section.addFeature(feature);
				}
			}
		}

		private void addNewerOptions() {
			Section section = new Section(SettingKeys.SECTION_OPTIONS, null);
			for (NewerOption option : NewerOption.values()) {
				BoundOptions.Place place = section.place(option.nameKey(), option.descriptionKey());
				Supplier<Integer> getter = () -> VersionOneConfig.this.options().get(option);
				Consumer<Integer> setter = value -> VersionOneConfig.this.setOption(option, value);
				if (option.isSwitch()) {
					section.add(new BoundOptions.Switch(place, () -> getter.get() == option.maximum(),
							isOn -> setter.accept(isOn ? option.maximum() : option.minimum())));
				} else if (option.valueKeys().isEmpty()) {
					section.add(new BoundOptions.Slider(place, option.minimum(), option.maximum(), getter, setter));
				} else {
					section.add(new BoundOptions.Dropdown<>(place, IntStream.rangeClosed(option.minimum(), option.maximum()).boxed().collect(Collectors.toList()),
							option.valueKeys().stream().map(this.english::text).toArray(String[]::new), getter, setter));
				}
			}
			section.addButton(SettingKeys.SOUND_DEVICE, SettingKeys.SOUND_DEVICE + SettingKeys.DESCRIPTION,
					this.english.text(SettingKeys.ONECONFIG_OPEN), () -> GuiUtils.displayScreen(new VersionConfigScreen(null)));
		}

		/** The options under one header of a tab. */
		private final class Section {
			private final String category;
			private final String name;
			private final OptionSubcategory subcategory;

			/** @param nameKey the key of the header, or {@code null} for none */
			private Section(final String categoryKey, final String nameKey) {
				this.category = PageBuilder.this.english.text(categoryKey);
				this.name = nameKey == null ? "" : PageBuilder.this.english.text(nameKey);
				this.subcategory = ConfigUtils.getSubCategory(VersionOneConfig.this.mod.defaultPage, this.category, this.name);
			}

			private BoundOptions.Place place(final String nameKey, final String descriptionKey) {
				return new BoundOptions.Place(PageBuilder.this.english.text(nameKey), PageBuilder.this.english.text(descriptionKey),
						this.category, this.name);
			}

			private void add(final BasicOption option) {
				this.subcategory.options.add(option);
			}

			private void addButton(final String nameKey, final String descriptionKey, final String buttonText, final Runnable action) {
				this.add(new ConfigButton(action, null, PageBuilder.this.english.text(nameKey),
						PageBuilder.this.english.text(descriptionKey), this.category, this.name, BoundOptions.HALF, buttonText));
			}

			/** The version of a feature and, if servers suggest one, whether it follows them. */
			private void addFeature(final Feature feature) {
				BundledEnglish english = PageBuilder.this.english;
				StringBuilder description = new StringBuilder(english.text(feature.descriptionKey()));
				String[] labels = new String[feature.versions().size()];
				for (int index = 0; index < labels.length; index++) {
					GameVersion version = feature.versions().get(index);
					labels[index] = version.id();
					// OneConfig wraps descriptions, but knows no line breaks.
					description.append(' ').append(english.text(feature.behaviorKey(version)));
				}
				this.add(new BoundOptions.Dropdown<>(
						new BoundOptions.Place(english.text(feature.nameKey()), description.toString(), this.category, this.name),
						feature.versions(), labels, () -> VersionOneConfig.this.choices().get(feature),
						version -> VersionOneConfig.this.setVersion(feature, version)));
				if (feature.kind().isSuggested()) {
					this.add(new BoundOptions.Checkbox(
							this.place(SettingKeys.FOLLOW_SERVER, SettingKeys.FOLLOW_SERVER + SettingKeys.DESCRIPTION),
							() -> VersionOneConfig.this.followsServer(feature),
							followServer -> VersionOneConfig.this.setFollowServer(feature, followServer)));
				}
			}
		}
	}
}
