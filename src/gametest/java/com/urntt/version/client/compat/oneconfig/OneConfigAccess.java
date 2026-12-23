package com.urntt.version.client.compat.oneconfig;

import cc.polyfrost.oneconfig.config.core.ConfigUtils;
import cc.polyfrost.oneconfig.config.elements.BasicOption;
import cc.polyfrost.oneconfig.config.elements.OptionCategory;
import cc.polyfrost.oneconfig.config.elements.OptionSubcategory;
import cc.polyfrost.oneconfig.gui.elements.BasicButton;
import cc.polyfrost.oneconfig.gui.elements.config.ConfigButton;
import cc.polyfrost.oneconfig.gui.pages.ModConfigPage;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Category;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;

/**
 * Lets the client game test, which lives in another package, look into the mod's OneConfig page and use its options the
 * way OneConfig's widgets do. Call it on the client thread, and only while OneConfig is installed. OneConfig's screen is
 * only used reflectively, because compiling against it needs OneConfig's libraries, which the build leaves out.
 */
public final class OneConfigAccess {
	private static final String SCREEN_CLASS = "cc.polyfrost.oneconfig.gui.OneConfigGui";
	private static final BundledEnglish ENGLISH = new BundledEnglish();

	private OneConfigAccess() {
	}

	/** An option of the page by what it shows and does, for tests that cannot use OneConfig's classes. */
	public static final class Option {
		private final BasicOption option;

		private Option(final BasicOption option) {
			this.option = option;
		}

		public String name() {
			return this.option.name;
		}

		public String description() {
			return this.option.description;
		}

		/** Whether it is a list of versions. */
		public boolean isDropdown() {
			return this.option instanceof BoundOptions.Dropdown;
		}

		/** The value, as OneConfig's widget reads it on every frame. */
		public Object get() {
			try {
				return this.option.get();
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
		}

		/** Writes a value the way OneConfig's widget does, through its protected {@code set}. */
		public void set(final Object value) {
			try {
				Method set = BasicOption.class.getDeclaredMethod("set", Object.class);
				set.setAccessible(true);
				set.invoke(this.option, value);
			} catch (NoSuchMethodException | IllegalAccessException e) {
				throw new AssertionError(e);
			} catch (InvocationTargetException e) {
				throw new AssertionError(e.getCause());
			}
		}

		/** Clicks a button as the player does. */
		public void click() {
			try {
				Field field = ConfigButton.class.getDeclaredField("button");
				field.setAccessible(true);
				((BasicButton) field.get(this.option)).onClick();
			} catch (NoSuchFieldException | IllegalAccessException e) {
				throw new AssertionError(e);
			}
		}
	}

	private static VersionOneConfig config() {
		return (VersionOneConfig) OneConfigBridge.settings().get();
	}

	/** The text the page shows for {@code key}. */
	public static String text(final String key) {
		return ENGLISH.text(key);
	}

	/** The names of the page's tabs, in order. */
	public static List<String> tabs() {
		return new ArrayList<>(config().mod.defaultPage.categories.keySet());
	}

	/** The options of each header on the tab {@code tab}, in order. */
	public static List<List<Option>> sections(final String tab) {
		OptionCategory category = config().mod.defaultPage.categories.get(tab);
		List<List<Option>> sections = new ArrayList<>();
		if (category != null) {
			for (OptionSubcategory subcategory : category.subcategories) {
				List<Option> options = new ArrayList<>();
				for (BasicOption option : subcategory.options) {
					options.add(new Option(option));
				}
				sections.add(options);
			}
		}
		return sections;
	}

	/** The switch or slider of an option that 1.8.9 lacks. */
	public static Option optionFor(final NewerOption option) {
		for (List<Option> section : sections(text(SettingKeys.SECTION_OPTIONS))) {
			for (Option shown : section) {
				if (shown.name().equals(text(option.nameKey()))) {
					return shown;
				}
			}
		}
		throw new AssertionError("the page has no option " + option);
	}

	/** The list with the versions of {@code feature}. */
	public static Option versionOf(final Feature feature) {
		return optionsOf(feature)[0];
	}

	/** Chooses {@code version} for {@code feature} as clicking it in the list does. */
	public static void choose(final Feature feature, final GameVersion version) {
		versionOf(feature).set(feature.versions().indexOf(version));
	}

	/** Whether {@code feature} follows the server; it is next to the feature's version. */
	public static Option followServerOf(final Feature feature) {
		return optionsOf(feature)[1];
	}

	private static Option[] optionsOf(final Feature feature) {
		for (List<Option> section : sections(text(categoryKey(feature)))) {
			for (int index = 0; index < section.size(); index++) {
				if (section.get(index).name().equals(text(feature.nameKey()))) {
					return new Option[] {section.get(index), index + 1 < section.size() ? section.get(index + 1) : null};
				}
			}
		}
		throw new AssertionError("the page has no option for " + feature);
	}

	private static String categoryKey(final Feature feature) {
		Category category = feature.category();
		return category.nameKey();
	}

	/** Flips the switch on the mod's card in OneConfig's list of mods. */
	public static void flipCardSwitch() {
		VersionOneConfig config = config();
		config.enabled = !config.enabled;
		config.save();
	}

	/** The file of OneConfig's current profile that holds the settings. */
	public static Path file() {
		return ConfigUtils.getProfileFile(OneConfigBridge.CONFIG_FILE_NAME).toPath();
	}

	/** What OneConfig does with every mod's settings when another profile takes effect. */
	public static void readFileAgain() {
		config().reInitialize();
	}

	/** Whether {@code screen} is OneConfig's, showing the mod's page. */
	public static boolean showsPage(final GuiScreen screen) {
		Object page = currentPage(screen);
		return page instanceof ModConfigPage && ((ModConfigPage) page).getPage() == config().mod.defaultPage;
	}

	/** Clicks the button of the tab {@code tab} on the open page. */
	public static void openTab(final GuiScreen screen, final String tab) {
		try {
			Field buttons = ModConfigPage.class.getDeclaredField("categories");
			buttons.setAccessible(true);
			for (Object button : (List<?>) buttons.get(currentPage(screen))) {
				if (((BasicButton) button).getText().equals(tab)) {
					((BasicButton) button).setToggled(true);
					((BasicButton) button).onClick();
					return;
				}
			}
		} catch (NoSuchFieldException | IllegalAccessException e) {
			throw new AssertionError(e);
		}
		throw new AssertionError("the page has no tab " + tab);
	}

	private static Object currentPage(final GuiScreen screen) {
		if (screen == null || !screen.getClass().getName().equals(SCREEN_CLASS)) {
			return null;
		}
		try {
			Field field = screen.getClass().getDeclaredField("currentPage");
			field.setAccessible(true);
			return field.get(screen);
		} catch (NoSuchFieldException | IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}
}
