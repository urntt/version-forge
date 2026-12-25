package com.urntt.version.client.option;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Kind;

/**
 * The options of 26.4.1's menus that 1.8.9 lacks, with the values at which the game behaves like 1.8.9 as defaults. This
 * is the single source of these options: the configuration files, the settings screen, OneConfig's page, and the tests
 * are derived from it.
 *
 * <p>An option is not a feature, because no version has only one of its values: presets leave the options alone. They
 * apply while the main toggle is on. {@linkplain Kind#DISPLAY Display} options do so everywhere; the others also need the
 * multiplayer mode's permission on servers without the mod, but no server suggests a value for them.
 */
public enum NewerOption {
	/** How much sprinting, flying, speed, and drawing a bow change the field of view, in percent. */
	FOV_EFFECTS("fov_effects", 0, 100, 100, true),
	/** How much nausea and portals distort the view, in percent. */
	DISTORTION("distortion", 0, 100, 100, true),
	/** How fast 26.4.1's enchantment glint moves, in percent of its greatest speed. */
	GLINT_SPEED("glint_speed", 0, 100, 50, true),
	/** How bright 26.4.1's enchantment glint is, in percent. */
	GLINT_STRENGTH("glint_strength", 0, 100, 75, true),
	/** How many blocks around a block its color of grass, leaves, or water is mixed from, in each direction. */
	BIOME_BLEND("biome_blend", 0, 7, 1, false),
	/** Whether the outline of a block has a black border and a bright line in it. */
	CONTRAST_OUTLINE("contrast_outline", Kind.DISPLAY),
	/** Whether the names of the sounds around the player are shown. */
	SUBTITLES("subtitles", Kind.DISPLAY),
	/** Whether a message that was not sent is there again when the chat opens. */
	CHAT_DRAFTS("chat_drafts", Kind.DISPLAY),
	/** Whether the sneak key toggles sneaking instead of having to be held. */
	SNEAK_TOGGLE("sneak_toggle", Kind.DISPLAY),
	/** Whether the attack key goes on until it is pressed again. */
	ATTACK_TOGGLE("attack_toggle", Kind.CLIENT_FEEL),
	/** Whether the use key goes on until it is pressed again. */
	USE_TOGGLE("use_toggle", Kind.CLIENT_FEEL),
	/** Whether the player holds things in the left hand and has the offhand on the right. */
	MAIN_HAND("main_hand", Kind.DISPLAY),
	/** Whether the player jumps by themself in front of a block one high. */
	AUTO_JUMP("auto_jump", Kind.CLIENT_FEEL),
	/** Whether the creative inventory has a page with what only commands give. */
	OPERATOR_TAB("operator_tab", Kind.DISPLAY);

	private static final int OFF = 0;
	private static final int ON = 1;
	private static final float HUNDRED = 100.0F;

	private final String id;
	private final Kind kind;
	private final int minimum;
	private final int maximum;
	private final int defaultValue;
	private final boolean isPercentage;

	/** An option that is on or off, and off by default. */
	NewerOption(final String id, final Kind kind) {
		this(id, kind, OFF, ON, OFF, false);
	}

	NewerOption(final String id, final int minimum, final int maximum, final int defaultValue, final boolean isPercentage) {
		this(id, Kind.DISPLAY, minimum, maximum, defaultValue, isPercentage);
	}

	NewerOption(final String id, final Kind kind, final int minimum, final int maximum, final int defaultValue, final boolean isPercentage) {
		this.id = id;
		this.kind = kind;
		this.minimum = minimum;
		this.maximum = maximum;
		this.defaultValue = defaultValue;
		this.isPercentage = isPercentage;
	}

	/** The option with an id, or {@code null} for none. */
	public static NewerOption byId(final String id) {
		for (NewerOption option : values()) {
			if (option.id.equals(id)) {
				return option;
			}
		}
		return null;
	}

	/** The name in the configuration files. */
	public String id() {
		return this.id;
	}

	/** Whether a server without the mod can rule the option out: not if it is a display option. */
	public Kind kind() {
		return this.kind;
	}

	public String nameKey() {
		return "option.version." + this.id;
	}

	public String descriptionKey() {
		return this.nameKey() + ".description";
	}

	/** Whether it is only on or off, that is 1 or 0. */
	public boolean isSwitch() {
		return this.minimum == OFF && this.maximum == ON;
	}

	public boolean isPercentage() {
		return this.isPercentage;
	}

	public int minimum() {
		return this.minimum;
	}

	public int maximum() {
		return this.maximum;
	}

	public int defaultValue() {
		return this.defaultValue;
	}

	/** The nearest value the option can have. */
	public int limit(final int value) {
		return Math.max(this.minimum, Math.min(value, this.maximum));
	}

	/** The value that applies right now. */
	public int value() {
		return ClientProxy.controller().option(this);
	}

	/** Whether a switch is on right now. */
	public boolean isOn() {
		return this.value() == ON;
	}

	/** The percentage that applies right now, from 0 to 1. */
	public float share() {
		return this.value() / HUNDRED;
	}
}
