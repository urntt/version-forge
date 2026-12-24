package com.urntt.version.client;

import com.urntt.version.client.config.EditableSettings;
import com.urntt.version.client.config.SceneRules;
import com.urntt.version.client.config.VersionSettings;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.feature.Kind;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Decides which version each feature follows on the client right now. It is the only place that combines the
 * settings of the configuration mode, the current {@link Scene}, the multiplayer mode, and the suggestions of a server
 * with the mod. Settings without scene rules allow every scene and reset nothing. Only used on the client thread.
 *
 * <ul>
 *   <li>While the main toggle is off, or in disabled mode, every feature behaves like vanilla.</li>
 *   <li>{@linkplain Kind#DISPLAY Display} features always follow the player's own version.</li>
 *   <li>The other features follow the player's own version in singleplayer, the server's suggestion on a server with
 *       the mod, or on one that takes this client for one of another version, unless the player declined it, and on any
 *       other server the player's own version only where the multiplayer mode allows that server.</li>
 * </ul>
 */
public final class VersionController {
	/** Outcome of {@link #toggle()}. */
	public enum ToggleResult {
		ENABLED,
		DISABLED,
		/** Disabled mode is selected, so nothing was changed. */
		UNAVAILABLE
	}

	private final Supplier<VersionSettings> settings;
	private final Supplier<Optional<EditableSettings>> editable;
	private Scene scene = Scene.NONE;
	/** The versions the server suggested, or {@code null} while the server has not shown that it has the mod. */
	private Choices suggestions;
	private boolean worldJoinedSinceStart = false;
	/** The rules and the server {@link #allowed} was decided for; every frame asks many times. */
	private SceneRules decidedRules;
	private Scene decidedServer = Scene.NONE;
	private boolean allowed;

	/**
	 * @param settings the settings that apply right now
	 * @param editable the settings the toggle key and the reset rules change right now, or none if nothing may change
	 *                 them
	 */
	public VersionController(final Supplier<VersionSettings> settings, final Supplier<Optional<EditableSettings>> editable) {
		this.settings = settings;
		this.editable = editable;
	}

	public Scene scene() {
		return this.scene;
	}

	/**
	 * Called when the player joins a world. Restores the scene's default of the main toggle if a reset rule applies:
	 * always with "reset on world exit", and for the first world since the game started with "reset on game exit".
	 * Applying the reset on join instead of on exit lets it pick the next scene's default and also works after a
	 * crash.
	 */
	public void onJoin(final Scene scene) {
		this.scene = scene;
		// A new connection starts without suggestions. The server sends them only after the login, which comes first.
		this.suggestions = null;
		if (scene.kind() == Scene.Kind.NONE) {
			return;
		}

		boolean firstWorld = !this.worldJoinedSinceStart;
		this.worldJoinedSinceStart = true;
		Optional<EditableSettings> editable = this.editable.get();
		if (!editable.isPresent()) {
			return;
		}
		SceneRules rules = editable.get().sceneRules();
		if (rules != null && (rules.resetOnWorldExit() || (rules.resetOnGameExit() && firstWorld))) {
			editable.get().setEnabled(scene.kind() == Scene.Kind.SINGLEPLAYER
					? rules.singleplayerDefault()
					: rules.multiplayerDefault());
		}
	}

	/** Called when the player leaves a world. The next server has to show again that it has the mod. */
	public void onDisconnect() {
		this.scene = Scene.NONE;
		this.suggestions = null;
	}

	/**
	 * Called when a server names itself, which it does once for each player who joins it, before it can suggest anything.
	 * Behind a proxy that is another server than before, while the connection stays the same.
	 */
	public void onServerNamed() {
		this.suggestions = null;
	}

	/** Called when the server, which has the mod, sends the versions it applies. */
	public void setSuggestions(final Choices suggestions) {
		this.suggestions = suggestions;
	}

	/**
	 * The versions the server suggests: those a server with the mod sent, or what the server expects of a client of its own
	 * version if it takes this one for such.
	 */
	public Optional<Choices> suggestions() {
		return Optional.ofNullable(this.effectiveSuggestions());
	}

	/** Whether the server the player is on applies {@code version} of {@code feature}, as far as the mod knows. */
	public boolean isServers(final Feature feature, final GameVersion version) {
		if (this.scene.kind() != Scene.Kind.MULTIPLAYER) {
			return this.version(feature) == version;
		}
		Choices suggestions = this.effectiveSuggestions();
		return suggestions != null && suggestions.get(feature) == version;
	}

	/** Whether the server has the mod, as far as the client knows. */
	public boolean hasServerMod() {
		return this.scene.kind() == Scene.Kind.SINGLEPLAYER || this.suggestions != null;
	}

	/**
	 * Whether the server does by itself what the newer behavior of {@code feature} is on a client of 1.8.9, because it is newer
	 * and takes this client for one of its own version.
	 */
	public boolean doesServerItself(final Feature feature) {
		Choices expected = this.scene.expected();
		return expected != null && expected.get(feature) == GameVersion.V26_4_1;
	}

	/**
	 * Whether the client draws what a server marks for {@code feature}. A server that does so without the mod is a newer one,
	 * which decides itself what its players see, so that the rules for such servers do not count.
	 */
	public boolean draws(final Feature feature) {
		VersionSettings settings = this.settings.get();
		Choices suggestions = this.scene.kind() == Scene.Kind.MULTIPLAYER ? this.effectiveSuggestions() : null;
		Choices choices = suggestions != null && settings.followsServer(feature) ? suggestions : settings.choices();
		return settings.enabled() && choices.get(feature) == GameVersion.V26_4_1;
	}

	private Choices effectiveSuggestions() {
		return this.suggestions != null ? this.suggestions : this.scene.expected();
	}

	/** The version {@code feature} follows on the client right now. */
	public GameVersion version(final Feature feature) {
		VersionSettings settings = this.settings.get();
		if (!settings.enabled()) {
			return GameVersion.VANILLA;
		}
		GameVersion own = settings.choices().get(feature);
		if (feature.kind() == Kind.DISPLAY || this.scene.kind() != Scene.Kind.MULTIPLAYER) {
			return own;
		}
		Choices suggestions = this.effectiveSuggestions();
		if (suggestions != null) {
			return settings.followsServer(feature) ? suggestions.get(feature) : own;
		}
		return this.allowsServerWithoutMod(settings) ? own : GameVersion.VANILLA;
	}

	/** Whether the player has the mod turned on. */
	public boolean isEnabled() {
		return this.settings.get().enabled();
	}

	/** The value of {@code option} that applies right now. Servers suggest none, so one that has the mod rules nothing out. */
	public int option(final NewerOption option) {
		VersionSettings settings = this.settings.get();
		boolean applies = settings.enabled() && (option.kind() == Kind.DISPLAY || !this.isLimited());
		return applies ? settings.options().get(option) : option.defaultValue();
	}

	/**
	 * Whether the multiplayer mode rules out the current server for the movement, timing, and server-rule features:
	 * the player is on a server that suggests no versions, and the multiplayer mode does not allow it.
	 */
	public boolean isLimited() {
		return this.scene.kind() == Scene.Kind.MULTIPLAYER && this.effectiveSuggestions() == null
				&& !this.allowsServerWithoutMod(this.settings.get());
	}

	/**
	 * The versions an integrated server hosted by this client applies: the player's own, or vanilla for every feature
	 * while the main toggle is off.
	 */
	public Choices hostChoices() {
		VersionSettings settings = this.settings.get();
		return settings.enabled() ? settings.choices() : Choices.VANILLA;
	}

	/**
	 * Flips and saves the main toggle in the settings of the configuration mode. Disabled mode changes nothing. On a
	 * server the multiplayer mode rules out, the toggle still changes the display features, so it is not blocked.
	 */
	public ToggleResult toggle() {
		Optional<EditableSettings> editable = this.editable.get();
		if (!editable.isPresent()) {
			return ToggleResult.UNAVAILABLE;
		}
		boolean enabled = !editable.get().enabled();
		editable.get().setEnabled(enabled);
		return enabled ? ToggleResult.ENABLED : ToggleResult.DISABLED;
	}

	private boolean allowsServerWithoutMod(final VersionSettings settings) {
		SceneRules rules = settings.sceneRules();
		if (rules == null) {
			return true;
		}
		if (rules != this.decidedRules || this.scene != this.decidedServer) {
			this.allowed = allows(rules, this.scene.address());
			this.decidedRules = rules;
			this.decidedServer = this.scene;
		}
		return this.allowed;
	}

	private static boolean allows(final SceneRules rules, final String address) {
		switch (rules.multiplayerMode()) {
			case WHITELIST:
				return isListed(rules.servers(), address);
			case BLACKLIST:
				return !isListed(rules.servers(), address);
			case DISABLED:
			default:
				return false;
		}
	}

	/** @param address the address the player connected to, or {@code null} if it is unknown */
	private static boolean isListed(final List<String> servers, final String address) {
		if (address != null) {
			for (String entry : servers) {
				if (ServerAddresses.matches(entry, address)) {
					return true;
				}
			}
		}
		return false;
	}
}
