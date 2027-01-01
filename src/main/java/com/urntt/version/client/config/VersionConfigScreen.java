package com.urntt.version.client.config;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.Texts;
import com.urntt.version.client.assets.NewerAssetEvents;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.option.OptionValues;
import com.urntt.version.client.sound.SoundOutput;
import com.urntt.version.feature.Category;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiListExtended;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;

/**
 * The configuration screen, built from vanilla widgets and laid out like vanilla's video settings: a scrolling list
 * of rows of buttons under section headers. The mode button comes first, then the presets and the main toggle, then the
 * features by category, each with its version and, if servers suggest one, whether it follows the server, and the options
 * 1.8.9 lacks. The settings below the mode button can only be edited in custom mode; in the other modes they are greyed
 * out and show what applies. OneConfig mode has no defaults, reset rules, or multiplayer rules, so their sections are left
 * out there, and a button opens the mod's page in OneConfig. Every change is saved immediately.
 */
public final class VersionConfigScreen extends GuiScreen {
	private static final int DONE_BUTTON_ID = 200;
	private static final int ROW_WIDTH = 310;
	/** What stays free beside the text on a button. */
	private static final int BUTTON_MARGIN = 4;
	private static final String ELLIPSIS = "...";
	private static final int HALF_WIDTH = 150;
	/** Three presets share a row. */
	private static final int PRESET_WIDTH = 100;
	/** A feature's version and whether it follows the server share a row. */
	private static final int FOLLOW_WIDTH = 105;
	private static final int VERSION_WIDTH = 200;
	private static final int ROW_HEIGHT = 25;
	private static final int BUTTON_HEIGHT = 20;
	private static final int LIST_TOP = 32;
	private static final int LIST_BOTTOM_MARGIN = 32;
	private static final int TITLE_Y = 15;
	/** Width the tooltips wrap at. */
	static final int TOOLTIP_WIDTH = 220;
	private static final int WHITE = 0xFFFFFF;

	private final GuiScreen parent;
	private final VersionConfig config = ClientProxy.config();
	/** The buttons in the list by the translation key of their caption, with the version for presets. */
	private final Map<String, Option> options = new LinkedHashMap<>();
	private OptionList optionList;
	private final List<String> soundDevices = ClientProxy.soundOutput().devices();

	/**
	 * Creates the screen. Forge's mod list calls this constructor reflectively.
	 *
	 * @param parent the screen to return to, or {@code null} to return to the game
	 */
	public VersionConfigScreen(final GuiScreen parent) {
		this.parent = parent;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(DONE_BUTTON_ID, this.width / 2 - 100, this.height - 27, I18n.format("gui.done")));
		this.options.clear();

		ConfigMode mode = this.config.mode();
		boolean editable = mode == ConfigMode.CUSTOM;
		VersionSettings shown = this.config.effective();

		List<Entry> entries = new ArrayList<>();
		// Everything below the mode changes its value and whether it can be edited, so choosing one starts over.
		entries.add(this.row(new CycleOption<>(SettingKeys.MODE, ROW_WIDTH, offeredModes(), mode, true,
				value -> I18n.format(value.labelKey()), this::modeTooltip,
				value -> this.changeAndReopen(() -> this.config.setMode(value)))));
		if (mode == ConfigMode.ONECONFIG) {
			entries.add(this.row(new ActionOption(SettingKeys.OPEN_ONECONFIG, ROW_WIDTH, I18n.format(SettingKeys.OPEN_ONECONFIG),
					I18n.format(SettingKeys.OPEN_ONECONFIG + SettingKeys.DESCRIPTION), true, OneConfigBridge::openPage)));
		}

		entries.add(new HeaderEntry(SettingKeys.SECTION_PRESETS));
		List<Option> presets = new ArrayList<>();
		for (GameVersion version : GameVersion.NEWEST_FIRST) {
			presets.add(new ActionOption(SettingKeys.PRESET + "." + version.id(), PRESET_WIDTH,
					I18n.format(SettingKeys.PRESET, version.id()),
					I18n.format(SettingKeys.PRESET + SettingKeys.DESCRIPTION, version.id()), editable,
					() -> this.changeAndReopen(() -> this.config.applyPreset(version))));
		}
		entries.add(this.row(presets.toArray(new Option[0])));

		entries.add(new HeaderEntry(SettingKeys.SECTION_CURRENT));
		entries.add(this.row(toggle(SettingKeys.ENABLED, ROW_WIDTH, shown.enabled(), editable, this.config::setEnabled)));

		for (Category category : Category.values()) {
			this.addFeatures(entries, category, shown, editable);
		}
		this.addNewerOptions(entries, shown.options(), editable);
		this.addNewerAssets(entries);
		SceneRules rules = shown.sceneRules();
		if (rules != null) {
			this.addSceneRules(entries, rules, editable);
		}
		this.optionList = new OptionList(entries);
	}

	/** The modes the player can choose: OneConfig mode only while OneConfig is installed. */
	private static List<ConfigMode> offeredModes() {
		return OneConfigBridge.isAvailable() ? Arrays.asList(ConfigMode.values())
				: Arrays.asList(ConfigMode.DISABLED, ConfigMode.CUSTOM);
	}

	/** Describes the mode. OneConfig mode has no multiplayer rules, so it warns like the multiplayer mode does. */
	private List<String> modeTooltip(final ConfigMode mode) {
		if (this.config.storedMode() == ConfigMode.ONECONFIG && mode != ConfigMode.ONECONFIG) {
			return Collections.singletonList(I18n.format(SettingKeys.ONECONFIG_MISSING));
		}
		return mode == ConfigMode.ONECONFIG
				? Arrays.asList(I18n.format(mode.descriptionKey()), "", I18n.format(SettingKeys.MULTIPLAYER_WARNING))
				: Collections.singletonList(I18n.format(mode.descriptionKey()));
	}

	/** Adds the features of {@code category}, if there are any, under its name. */
	private void addFeatures(final List<Entry> entries, final Category category, final VersionSettings shown,
			final boolean editable) {
		boolean first = true;
		for (final Feature feature : Features.ALL) {
			if (feature.category() != category) {
				continue;
			}
			if (first) {
				entries.add(new HeaderEntry(category.nameKey()));
				first = false;
			}
			boolean suggested = feature.kind().isSuggested();
			Option version = new CycleOption<>(feature.nameKey(), suggested ? VERSION_WIDTH : ROW_WIDTH, feature.versions(),
					shown.choices().get(feature), editable, GameVersion::id, value -> featureTooltip(feature, value),
					value -> this.config.setVersion(feature, value));
			entries.add(suggested
					? this.row(version, new BooleanOption(followKey(feature), SettingKeys.FOLLOW_SERVER, FOLLOW_WIDTH,
							shown.followsServer(feature), editable, value -> this.config.setFollowServer(feature, value)))
					: this.row(version));
		}
	}

	/** Adds the options 1.8.9 lacks: switches, lists, and sliders, two to a row, which are as wide as vanilla's. */
	private void addNewerOptions(final List<Entry> entries, final OptionValues values, final boolean editable) {
		entries.add(new HeaderEntry(SettingKeys.SECTION_OPTIONS));
		List<Option> options = new ArrayList<>();
		for (NewerOption option : NewerOption.values()) {
			int value = values.get(option);
			if (option.isSwitch()) {
				options.add(new BooleanOption(option.nameKey(), option.nameKey(), HALF_WIDTH, value == option.maximum(), editable,
						isOn -> this.config.setOption(option, isOn ? option.maximum() : option.minimum())));
			} else if (option.valueKeys().isEmpty()) {
				options.add(new SliderOption(option, HALF_WIDTH, value, editable, chosen -> this.config.setOption(option, chosen)));
			} else {
				options.add(new CycleOption<>(option.nameKey(), HALF_WIDTH,
						IntStream.rangeClosed(option.minimum(), option.maximum()).boxed().collect(Collectors.toList()), value, editable,
						each -> Texts.optionValue(option, each), each -> Collections.singletonList(I18n.format(option.descriptionKey())),
						chosen -> this.config.setOption(option, chosen)));
			}
		}
		for (int first = 0; first < options.size(); first += 2) {
			entries.add(this.row(options.subList(first, Math.min(first + 2, options.size())).toArray(new Option[0])));
		}
		this.addSoundDevice(entries);
	}

	/** Adds the button that goes through the devices for the sounds, which also works in OneConfig mode. */
	private void addSoundDevice(final List<Entry> entries) {
		String chosen = this.config.soundDevice();
		Set<String> devices = new LinkedHashSet<>();
		devices.add(SoundOutput.DEFAULT);
		devices.addAll(this.soundDevices);
		// It may not be plugged in right now.
		devices.add(chosen);
		entries.add(this.row(new CycleOption<>(SettingKeys.SOUND_DEVICE, ROW_WIDTH, new ArrayList<>(devices), chosen,
				this.config.mode() != ConfigMode.DISABLED,
				device -> device.equals(SoundOutput.DEFAULT) ? I18n.format(SettingKeys.SOUND_DEVICE_DEFAULT) : this.shorten(device),
				device -> {
					String description = I18n.format(SettingKeys.SOUND_DEVICE + SettingKeys.DESCRIPTION);
					return device.equals(this.shorten(device)) ? Collections.singletonList(description) : Arrays.asList(device, description);
				},
				this.config::setSoundDevice)));
	}

	/** Leaves out the end of a name that does not fit on its button, which the tooltip then has. */
	private String shorten(final String device) {
		int room = ROW_WIDTH - 2 * BUTTON_MARGIN - this.fontRendererObj.getStringWidth(Texts.labelled(SettingKeys.SOUND_DEVICE, ""));
		return this.fontRendererObj.getStringWidth(device) <= room ? device
				: this.fontRendererObj.trimStringToWidth(device, room - this.fontRendererObj.getStringWidth(ELLIPSIS)) + ELLIPSIS;
	}

	/** Adds the button that opens the screen about the newer sounds and textures, which works in every mode. */
	private void addNewerAssets(final List<Entry> entries) {
		NewerAssetEvents assets = ClientProxy.newerAssets();
		entries.add(new HeaderEntry(SettingKeys.SECTION_NEWER_ASSETS));
		entries.add(this.row(new ActionOption(SettingKeys.NEWER_ASSETS, ROW_WIDTH,
				I18n.format(SettingKeys.NEWER_ASSETS, assets.present(), assets.total()),
				I18n.format(SettingKeys.NEWER_ASSETS + SettingKeys.DESCRIPTION), true,
				() -> this.mc.displayGuiScreen(assets.screen(this)))));
	}

	/** What the feature changes, how it behaves in the version on its button, its kind, and the server's suggestion. */
	private static List<String> featureTooltip(final Feature feature, final GameVersion version) {
		List<String> lines = new ArrayList<>(Arrays.asList(I18n.format(feature.descriptionKey()), "",
				I18n.format(feature.behaviorKey(version)),
				EnumChatFormatting.GRAY + I18n.format(feature.kind().descriptionKey())));
		Optional<Choices> suggestions = ClientProxy.controller().suggestions();
		if (feature.kind().isSuggested() && suggestions.isPresent()) {
			lines.add(I18n.format(SettingKeys.SUGGESTED, suggestions.get().get(feature).id()));
		}
		return lines;
	}

	/** Adds the defaults, the reset rules, and the multiplayer rules. */
	private void addSceneRules(final List<Entry> entries, final SceneRules rules, final boolean editable) {
		entries.add(new HeaderEntry(SettingKeys.SECTION_DEFAULTS));
		entries.add(this.row(
				toggle(SettingKeys.SINGLEPLAYER_DEFAULT, HALF_WIDTH, rules.singleplayerDefault(), editable,
						this.config::setSingleplayerDefault),
				toggle(SettingKeys.MULTIPLAYER_DEFAULT, HALF_WIDTH, rules.multiplayerDefault(), editable,
						this.config::setMultiplayerDefault)));

		entries.add(new HeaderEntry(SettingKeys.SECTION_RESET));
		entries.add(this.row(
				toggle(SettingKeys.RESET_ON_WORLD_EXIT, HALF_WIDTH, rules.resetOnWorldExit(), editable,
						this.config::setResetOnWorldExit),
				toggle(SettingKeys.RESET_ON_GAME_EXIT, HALF_WIDTH, rules.resetOnGameExit(), editable,
						this.config::setResetOnGameExit)));

		entries.add(new HeaderEntry(SettingKeys.SECTION_MULTIPLAYER));
		entries.add(this.row(
				new CycleOption<>(SettingKeys.MULTIPLAYER_MODE, HALF_WIDTH, Arrays.asList(MultiplayerMode.values()),
						rules.multiplayerMode(), editable, value -> I18n.format(value.labelKey()),
						value -> Arrays.asList(I18n.format(value.descriptionKey()), "", I18n.format(SettingKeys.MULTIPLAYER_WARNING)),
						this.config::setMultiplayerMode),
				new ActionOption(SettingKeys.EDIT_SERVERS, HALF_WIDTH, I18n.format(SettingKeys.EDIT_SERVERS),
						I18n.format(SettingKeys.EDIT_SERVERS + SettingKeys.DESCRIPTION), editable,
						() -> this.mc.displayGuiScreen(this.serverListScreen()))));
	}

	/** Applies a change that affects other buttons, and lays the screen out again with their new state. */
	private void changeAndReopen(final Runnable change) {
		change.run();
		this.mc.displayGuiScreen(new VersionConfigScreen(this.parent));
	}

	/** The server list's editor; the game test also opens it, because its row is out of view at small sizes. */
	ServerListScreen serverListScreen() {
		return new ServerListScreen(this, this.config);
	}

	/** The name of a feature's "follow server" button in {@link #buttons()}; all of them share their caption. */
	static String followKey(final Feature feature) {
		return SettingKeys.FOLLOW_SERVER + "." + feature.id();
	}

	private RowEntry row(final Option... options) {
		for (Option option : options) {
			this.options.put(option.name, option);
		}
		return new RowEntry(Arrays.asList(options));
	}

	/** The buttons in the list by name, so the game test can inspect them. */
	Map<String, GuiButton> buttons() {
		Map<String, GuiButton> buttons = new LinkedHashMap<>();
		for (Map.Entry<String, Option> entry : this.options.entrySet()) {
			entry.getValue().button.displayString = entry.getValue().label();
			buttons.put(entry.getKey(), entry.getValue().button);
		}
		return Collections.unmodifiableMap(buttons);
	}

	/** The wrapped lines of the tooltip of the button {@code name}, so the game test can measure it. */
	List<String> tooltipLines(final String name) {
		return this.wrap(this.options.get(name).tooltip());
	}

	/** Scrolls the list so that the row of the button {@code name} is in view, for the game test. */
	void scrollTo(final String name) {
		this.optionList.scrollTo(this.options.get(name));
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		this.optionList.handleMouseInput();
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		this.optionList.mouseClicked(mouseX, mouseY, mouseButton);
	}

	@Override
	protected void mouseReleased(final int mouseX, final int mouseY, final int state) {
		super.mouseReleased(mouseX, mouseY, state);
		this.optionList.mouseReleased(mouseX, mouseY, state);
	}

	@Override
	protected void actionPerformed(final GuiButton button) {
		if (button.enabled && button.id == DONE_BUTTON_ID) {
			this.close();
		}
	}

	@Override
	protected void keyTyped(final char typedChar, final int keyCode) {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.close();
		}
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
		this.drawDefaultBackground();
		this.optionList.drawScreen(mouseX, mouseY, partialTicks);
		this.drawCenteredString(this.fontRendererObj, I18n.format(SettingKeys.TITLE), this.width / 2, TITLE_Y, WHITE);
		super.drawScreen(mouseX, mouseY, partialTicks);

		List<String> tooltip = this.hoveredTooltip(mouseX, mouseY);
		if (!tooltip.isEmpty()) {
			this.drawHoveringText(tooltip, mouseX, mouseY);
		}
	}

	private void close() {
		// Features that now follow the newer version may lack their sounds and textures.
		this.mc.displayGuiScreen(ClientProxy.newerAssets().before(this.parent));
	}

	/** Returns the wrapped tooltip lines of the button under the mouse, or an empty list if there are none. */
	private List<String> hoveredTooltip(final int mouseX, final int mouseY) {
		if (!this.optionList.isMouseYWithinSlotBounds(mouseY)) {
			return Collections.emptyList();
		}
		int index = this.optionList.getSlotIndexFromScreenCoords(mouseX, mouseY);
		return index >= 0 ? this.wrap(this.optionList.getListEntry(index).hoveredTooltip())
				: Collections.<String>emptyList();
	}

	private List<String> wrap(final List<String> paragraphs) {
		List<String> lines = new ArrayList<>();
		for (String paragraph : paragraphs) {
			if (paragraph.isEmpty()) {
				lines.add("");
			} else {
				lines.addAll(this.fontRendererObj.listFormattedStringToWidth(paragraph, TOOLTIP_WIDTH));
			}
		}
		return lines;
	}

	/** An on/off setting whose name is the translation key of its caption. */
	private static BooleanOption toggle(final String key, final int width, final boolean value, final boolean enabled,
			final Consumer<Boolean> setter) {
		return new BooleanOption(key, key, width, value, enabled, setter);
	}

	private final class OptionList extends GuiListExtended {
		private final List<Entry> entries;

		private OptionList(final List<Entry> entries) {
			super(VersionConfigScreen.this.mc, VersionConfigScreen.this.width, VersionConfigScreen.this.height, LIST_TOP,
					VersionConfigScreen.this.height - LIST_BOTTOM_MARGIN, ROW_HEIGHT);
			this.entries = entries;
		}

		private void scrollTo(final Option option) {
			for (int i = 0; i < this.entries.size(); i++) {
				if (this.entries.get(i) instanceof RowEntry && ((RowEntry) this.entries.get(i)).options.contains(option)) {
					this.scrollBy(i * ROW_HEIGHT - this.getAmountScrolled());
				}
			}
		}

		@Override
		public Entry getListEntry(final int index) {
			return this.entries.get(index);
		}

		@Override
		protected int getSize() {
			return this.entries.size();
		}

		@Override
		public int getListWidth() {
			return ROW_WIDTH;
		}

		@Override
		protected int getScrollBarX() {
			return this.width / 2 + ROW_WIDTH / 2 + 10;
		}
	}

	private abstract static class Entry implements GuiListExtended.IGuiListEntry {
		/** The tooltip's paragraphs for the mouse position last drawn, see {@link Option#tooltip}; empty for none. */
		List<String> hoveredTooltip() {
			return Collections.emptyList();
		}

		@Override
		public void setSelected(final int slotIndex, final int x, final int y) {
		}

		@Override
		public boolean mousePressed(final int slotIndex, final int mouseX, final int mouseY, final int mouseButton,
				final int relativeX, final int relativeY) {
			return false;
		}

		@Override
		public void mouseReleased(final int slotIndex, final int x, final int y, final int mouseButton,
				final int relativeX, final int relativeY) {
		}
	}

	private final class HeaderEntry extends Entry {
		private final String key;

		private HeaderEntry(final String key) {
			this.key = key;
		}

		@Override
		public void drawEntry(final int slotIndex, final int x, final int y, final int listWidth, final int slotHeight,
				final int mouseX, final int mouseY, final boolean isSelected) {
			String text = EnumChatFormatting.BOLD + I18n.format(this.key);
			int textY = y + (BUTTON_HEIGHT - VersionConfigScreen.this.fontRendererObj.FONT_HEIGHT) / 2 + 1;
			VersionConfigScreen.this.drawCenteredString(VersionConfigScreen.this.fontRendererObj, text,
					VersionConfigScreen.this.width / 2, textY, WHITE);
		}
	}

	/** A row of buttons, spread over the row's width. */
	private final class RowEntry extends Entry {
		private final List<Option> options;

		private RowEntry(final List<Option> options) {
			this.options = options;
		}

		@Override
		List<String> hoveredTooltip() {
			for (Option option : this.options) {
				if (option.button.isMouseOver()) {
					return option.tooltip();
				}
			}
			return Collections.emptyList();
		}

		@Override
		public void drawEntry(final int slotIndex, final int x, final int y, final int listWidth, final int slotHeight,
				final int mouseX, final int mouseY, final boolean isSelected) {
			int spare = ROW_WIDTH;
			for (Option option : this.options) {
				spare -= option.button.width;
			}
			int left = VersionConfigScreen.this.width / 2 - ROW_WIDTH / 2;
			for (Option option : this.options) {
				option.button.xPosition = left;
				option.button.yPosition = y;
				option.button.displayString = option.label();
				option.button.drawButton(VersionConfigScreen.this.mc, mouseX, mouseY);
				left += option.button.width + (this.options.size() > 1 ? spare / (this.options.size() - 1) : 0);
			}
		}

		@Override
		public boolean mousePressed(final int slotIndex, final int mouseX, final int mouseY, final int mouseButton,
				final int relativeX, final int relativeY) {
			for (Option option : this.options) {
				// A disabled button never reports a press.
				if (mouseButton == 0 && option.button.mousePressed(VersionConfigScreen.this.mc, mouseX, mouseY)) {
					option.button.playPressSound(VersionConfigScreen.this.mc.getSoundHandler());
					option.press();
					return true;
				}
			}
			return false;
		}

		@Override
		public void mouseReleased(final int slotIndex, final int x, final int y, final int mouseButton,
				final int relativeX, final int relativeY) {
			for (Option option : this.options) {
				option.button.mouseReleased(x, y);
			}
		}
	}

	/** A button in the list. */
	private abstract static class Option {
		/** What {@link VersionConfigScreen#buttons()} calls it: usually the translation key of its caption. */
		final String name;
		final GuiButton button;

		Option(final String name, final int width, final boolean enabled) {
			this(name, new GuiButton(0, 0, 0, width, BUTTON_HEIGHT, ""), enabled);
		}

		Option(final String name, final GuiButton button, final boolean enabled) {
			this.name = name;
			this.button = button;
			this.button.enabled = enabled;
		}

		/** The button's current text. */
		abstract String label();

		/** The tooltip's paragraphs, not wrapped; an empty one stands for an empty line. */
		abstract List<String> tooltip();

		abstract void press();
	}

	/** An on/off setting whose tooltip is the translation of {@code key + ".description"}. */
	private static final class BooleanOption extends Option {
		private final String key;
		private final Consumer<Boolean> setter;
		private boolean value;

		BooleanOption(final String name, final String key, final int width, final boolean value, final boolean enabled,
				final Consumer<Boolean> setter) {
			super(name, width, enabled);
			this.key = key;
			this.value = value;
			this.setter = setter;
		}

		@Override
		String label() {
			return Texts.optionStatus(this.key, this.value);
		}

		@Override
		List<String> tooltip() {
			return Collections.singletonList(I18n.format(this.key + SettingKeys.DESCRIPTION));
		}

		@Override
		void press() {
			this.value = !this.value;
			this.setter.accept(this.value);
		}
	}

	/** A number that the player drags. It is saved once they let go. */
	private static final class SliderOption extends Option {
		/** The width of the part that moves, half of which is left of the value's place. */
		private static final int HANDLE_WIDTH = 8;

		private final NewerOption option;
		private final Consumer<Integer> setter;
		private int value;

		SliderOption(final NewerOption option, final int width, final int value, final boolean enabled, final Consumer<Integer> setter) {
			super(option.nameKey(), new Slider(width), enabled);
			this.option = option;
			this.value = value;
			this.setter = setter;
			((Slider) this.button).owner = this;
		}

		@Override
		String label() {
			return Texts.labelled(this.name, Texts.optionValue(this.option, this.value));
		}

		@Override
		List<String> tooltip() {
			return Collections.singletonList(I18n.format(this.option.descriptionKey()));
		}

		@Override
		void press() {
		}

		private void drag(final int mouseX) {
			float place = (mouseX - this.button.xPosition - HANDLE_WIDTH / 2) / (float) (this.button.width - HANDLE_WIDTH);
			this.value = this.option.valueAt(Math.max(0.0F, Math.min(place, 1.0F)));
		}

		private int handleX() {
			return this.button.xPosition + Math.round(this.option.place(this.value) * (this.button.width - HANDLE_WIDTH));
		}
	}

	/** Vanilla draws a slider like a button that is off, with a part that looks like one that is on. */
	private static final class Slider extends GuiButton {
		private static final int HANDLE_TOP = 66;
		private static final int HANDLE_RIGHT = 196;

		private SliderOption owner;
		private boolean isDragged;

		Slider(final int width) {
			super(0, 0, 0, width, BUTTON_HEIGHT, "");
		}

		@Override
		protected int getHoverState(final boolean isHovered) {
			return 0;
		}

		/** Called while the button is drawn, with its texture bound. */
		@Override
		protected void mouseDragged(final Minecraft minecraft, final int mouseX, final int mouseY) {
			if (this.isDragged) {
				this.owner.drag(mouseX);
				this.displayString = this.owner.label();
			}
			int halfHandle = SliderOption.HANDLE_WIDTH / 2;
			this.drawTexturedModalRect(this.owner.handleX(), this.yPosition, 0, HANDLE_TOP, halfHandle, BUTTON_HEIGHT);
			this.drawTexturedModalRect(this.owner.handleX() + halfHandle, this.yPosition, HANDLE_RIGHT, HANDLE_TOP, halfHandle, BUTTON_HEIGHT);
		}

		@Override
		public boolean mousePressed(final Minecraft minecraft, final int mouseX, final int mouseY) {
			this.isDragged = super.mousePressed(minecraft, mouseX, mouseY);
			if (this.isDragged) {
				this.owner.drag(mouseX);
			}
			return this.isDragged;
		}

		@Override
		public void mouseReleased(final int mouseX, final int mouseY) {
			if (this.isDragged) {
				this.isDragged = false;
				this.owner.setter.accept(this.owner.value);
			}
		}
	}

	/** Cycles through {@code values}; the tooltip describes the selected one. */
	private static final class CycleOption<T> extends Option {
		private final List<T> values;
		private final Function<T, String> valueLabel;
		private final Function<T, List<String>> tooltip;
		private final Consumer<T> setter;
		private T value;

		CycleOption(final String key, final int width, final List<T> values, final T value, final boolean enabled,
				final Function<T, String> valueLabel, final Function<T, List<String>> tooltip, final Consumer<T> setter) {
			super(key, width, enabled);
			this.values = values;
			this.value = value;
			this.valueLabel = valueLabel;
			this.tooltip = tooltip;
			this.setter = setter;
		}

		@Override
		String label() {
			return Texts.labelled(this.name, this.valueLabel.apply(this.value));
		}

		@Override
		List<String> tooltip() {
			return this.tooltip.apply(this.value);
		}

		@Override
		void press() {
			this.value = this.values.get((this.values.indexOf(this.value) + 1) % this.values.size());
			this.setter.accept(this.value);
		}
	}

	/** A button that runs an action. */
	private static final class ActionOption extends Option {
		private final String label;
		private final String tooltip;
		private final Runnable action;

		ActionOption(final String name, final int width, final String label, final String tooltip, final boolean enabled,
				final Runnable action) {
			super(name, width, enabled);
			this.label = label;
			this.tooltip = tooltip;
			this.action = action;
		}

		@Override
		String label() {
			return this.label;
		}

		@Override
		List<String> tooltip() {
			return Collections.singletonList(this.tooltip);
		}

		@Override
		void press() {
			this.action.run();
		}
	}
}
