package com.urntt.version.client;

import static com.urntt.version.feature.TestFeatures.CLIENT_FEEL;
import static com.urntt.version.feature.TestFeatures.DISPLAY;
import static com.urntt.version.feature.TestFeatures.SERVER_RULE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.client.config.EditableSettings;
import com.urntt.version.client.config.MultiplayerMode;
import com.urntt.version.client.config.SceneRules;
import com.urntt.version.client.config.VersionValues;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.option.OptionValues;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.feature.TestFeatures;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Checks which version each kind of feature follows in every situation, and when the main toggle is reset. */
class VersionControllerTest {
	private static final GameVersion OLD = GameVersion.VANILLA;
	private static final GameVersion NEW = GameVersion.V26_4_1;
	private static final Scene SERVER_A = Scene.multiplayer("a.example.com");
	private static final Scene SERVER_B = Scene.multiplayer("b.example.com:25570");
	private static final Scene UNKNOWN_SERVER = Scene.multiplayer(null);
	private static final Choices ALL_NEW = Choices.VANILLA.with(DISPLAY, NEW).with(CLIENT_FEEL, NEW).with(SERVER_RULE, NEW);

	private final Settings settings = new Settings();
	/** A fresh controller stands for a game that has just started. */
	private VersionController controller;

	@BeforeEach
	void setUp() {
		this.controller = new VersionController(() -> this.settings, () -> Optional.<EditableSettings>of(this.settings));
	}

	@Test
	void singleplayerFollowsThePlayersOwnVersions() {
		this.controller.onJoin(Scene.SINGLEPLAYER);
		this.expect(NEW, NEW, NEW, "in singleplayer");
		assertFalse(this.controller.isLimited());
		assertEquals(ALL_NEW, this.controller.hostChoices(), "an integrated server should follow its host");
	}

	@Test
	void disabledMultiplayerModeKeepsAllButDisplayFeaturesOff() {
		this.controller.onJoin(SERVER_A);
		this.expect(NEW, OLD, OLD, "on a server without the mod");
		assertTrue(this.controller.isLimited());
	}

	@Test
	void whitelistAllowsOnlyListedServers() {
		this.settings.multiplayer(MultiplayerMode.WHITELIST, "a.example.com");
		this.controller.onJoin(SERVER_A);
		this.expect(NEW, NEW, NEW, "on a whitelisted server");
		assertFalse(this.controller.isLimited());
		this.controller.onJoin(SERVER_B);
		this.expect(NEW, OLD, OLD, "on a server that is not in the whitelist");
		this.controller.onJoin(UNKNOWN_SERVER);
		this.expect(NEW, OLD, OLD, "on a server with an unknown address");
	}

	@Test
	void blacklistAllowsEveryServerExceptListedOnes() {
		this.settings.multiplayer(MultiplayerMode.BLACKLIST, "a.example.com");
		this.controller.onJoin(SERVER_B);
		this.expect(NEW, NEW, NEW, "on a server that is not in the blacklist");
		this.controller.onJoin(SERVER_A);
		this.expect(NEW, OLD, OLD, "on a blacklisted server");
		this.settings.multiplayer(MultiplayerMode.BLACKLIST, "b.example.com");
		this.expect(NEW, NEW, NEW, "after the list changed while connected");
	}

	@Test
	void aServerWithTheModSuggestsItsVersions() {
		this.controller.onJoin(SERVER_A);
		this.controller.setSuggestions(Choices.VANILLA.with(SERVER_RULE, GameVersion.V1_7_10));
		this.expect(NEW, OLD, GameVersion.V1_7_10, "on a server with the mod");
		assertFalse(this.controller.isLimited(), "the multiplayer mode does not limit a server with the mod");

		this.settings.declined = Collections.singleton(CLIENT_FEEL);
		this.expect(NEW, NEW, GameVersion.V1_7_10, "after declining one suggestion");
	}

	@Test
	void aServerThatTakesTheClientForItsOwnVersionSuggestsWhatItExpects() {
		Scene newer = Scene.translated("a.example.com", TestFeatures.NEWER_SINCE);
		// The features of the tests are not in the registry, which the expected versions are taken from.
		this.controller.onJoin(newer);
		this.expect(NEW, OLD, OLD, "on a newer server that expects nothing of them");
		assertEquals(Optional.of(Choices.expectedAt(TestFeatures.NEWER_SINCE)), this.controller.suggestions());
		assertEquals(NEW, this.controller.version(Features.VELOCITY_CUTOFF), "the server expects its own velocity cutoff");
		assertFalse(this.controller.isLimited(), "the multiplayer mode does not limit such a server");

		this.settings.declined = new HashSet<>(Arrays.asList(CLIENT_FEEL, Features.VELOCITY_CUTOFF));
		this.expect(NEW, NEW, OLD, "after declining one suggestion");
		assertEquals(OLD, this.controller.version(Features.VELOCITY_CUTOFF), "the player's own velocity cutoff");

		this.controller.setSuggestions(Choices.VANILLA.with(SERVER_RULE, NEW));
		this.expect(NEW, NEW, NEW, "on a newer server with the mod");
		this.controller.onServerNamed();
		this.expect(NEW, NEW, OLD, "on the next server behind the proxy");

		this.controller.onJoin(SERVER_A);
		assertEquals(Optional.empty(), this.controller.suggestions());
	}

	@Test
	void suggestionsEndWhenAnotherServerBehindTheProxyNamesItself() {
		this.controller.onJoin(SERVER_A);
		this.controller.setSuggestions(ALL_NEW);
		this.controller.onServerNamed();
		this.expect(NEW, OLD, OLD, "on the next server behind the proxy");
		assertTrue(this.controller.isLimited());
		this.controller.setSuggestions(ALL_NEW);
		this.expect(NEW, NEW, NEW, "after that server's suggestions");
	}

	@Test
	void suggestionsEndWithTheConnection() {
		this.controller.onJoin(SERVER_A);
		this.controller.setSuggestions(ALL_NEW);
		this.expect(NEW, NEW, NEW, "on a server with the mod");
		this.controller.onDisconnect();
		assertEquals(Optional.empty(), this.controller.suggestions());

		this.controller.onJoin(SERVER_A);
		this.controller.setSuggestions(ALL_NEW);
		this.controller.onJoin(SERVER_A);
		this.expect(NEW, OLD, OLD, "after joining again without a new suggestion");
	}

	@Test
	void theMainToggleTurnsEverythingOff() {
		this.settings.enabled = false;
		this.controller.onJoin(Scene.SINGLEPLAYER);
		this.expect(OLD, OLD, OLD, "with the main toggle off");
		assertEquals(Choices.VANILLA, this.controller.hostChoices(), "the host should then apply vanilla's rules");
		this.controller.onJoin(SERVER_A);
		this.controller.setSuggestions(ALL_NEW);
		this.expect(OLD, OLD, OLD, "with the main toggle off on a server with the mod");
	}

	@Test
	void settingsWithoutSceneRulesAllowEveryServerAndResetNothing() {
		this.settings.rules = null;
		this.controller.onJoin(UNKNOWN_SERVER);
		this.expect(NEW, NEW, NEW, "without scene rules");
		assertFalse(this.controller.isLimited());
		assertTrue(this.settings.enabled);
	}

	@Test
	void theToggleFlipsTheSettingUnlessNothingMayChangeIt() {
		assertEquals(VersionController.ToggleResult.DISABLED, this.controller.toggle());
		assertFalse(this.settings.enabled);
		assertEquals(VersionController.ToggleResult.ENABLED, this.controller.toggle());
		assertTrue(this.settings.enabled);

		VersionController disabledMode = new VersionController(() -> VersionValues.DISABLED, Optional::empty);
		disabledMode.onJoin(Scene.SINGLEPLAYER);
		assertEquals(VersionController.ToggleResult.UNAVAILABLE, disabledMode.toggle());
		assertEquals(OLD, disabledMode.version(DISPLAY));
	}

	@Test
	void worldExitResetRestoresTheDefaultOfEveryJoinedScene() {
		this.settings.rules = new SceneRules(true, false, true, false, MultiplayerMode.DISABLED, Collections.<String>emptyList());
		this.settings.enabled = false;
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertTrue(this.settings.enabled, "the singleplayer default should be restored");
		this.controller.onJoin(SERVER_A);
		assertFalse(this.settings.enabled, "the server default should be restored");
	}

	@Test
	void gameExitResetAppliesToTheFirstWorldOnly() {
		this.settings.rules = new SceneRules(true, true, false, true, MultiplayerMode.DISABLED, Collections.<String>emptyList());
		this.settings.enabled = false;
		this.controller.onJoin(Scene.SINGLEPLAYER);
		assertTrue(this.settings.enabled, "the first world after starting should restore the default");
		this.settings.enabled = false;
		this.controller.onJoin(SERVER_A);
		assertFalse(this.settings.enabled, "later worlds should keep the last state");
	}

	@Test
	void optionsApplyWhereTheirKindMay() {
		this.settings.options = OptionValues.DEFAULTS.with(NewerOption.DISTORTION, 40).with(NewerOption.SNEAK_TOGGLE, 1)
				.with(NewerOption.ATTACK_TOGGLE, 1);
		this.expectOptions(40, 1, 1, "in a world of one's own");

		this.controller.onJoin(SERVER_A);
		this.expectOptions(40, 1, 0, "on a server without the mod");
		this.controller.setSuggestions(Choices.VANILLA);
		this.expectOptions(40, 1, 1, "on a server with the mod, which suggests nothing about options");

		this.controller.onJoin(SERVER_A);
		this.settings.multiplayer(MultiplayerMode.WHITELIST, "a.example.com");
		this.expectOptions(40, 1, 1, "on a server the multiplayer mode allows");

		this.settings.enabled = false;
		this.expectOptions(NewerOption.DISTORTION.defaultValue(), 0, 0, "with the mod off");
	}

	private void expectOptions(final int distortion, final int sneakToggle, final int attackToggle, final String situation) {
		assertEquals(distortion, this.controller.option(NewerOption.DISTORTION), "distortion " + situation);
		assertEquals(sneakToggle, this.controller.option(NewerOption.SNEAK_TOGGLE), "sneak toggle " + situation);
		assertEquals(attackToggle, this.controller.option(NewerOption.ATTACK_TOGGLE), "attack toggle " + situation);
	}

	private void expect(final GameVersion display, final GameVersion clientFeel, final GameVersion serverRule,
			final String situation) {
		assertEquals(display, this.controller.version(DISPLAY), "display feature " + situation);
		assertEquals(clientFeel, this.controller.version(CLIENT_FEEL), "client feel feature " + situation);
		assertEquals(serverRule, this.controller.version(SERVER_RULE), "server rule feature " + situation);
	}

	/** Settings with everything on the newest version, that the tests change directly. */
	private static final class Settings implements EditableSettings {
		private boolean enabled = true;
		private SceneRules rules = SceneRules.DEFAULTS;
		private OptionValues options = OptionValues.DEFAULTS;
		private Set<Feature> declined = Collections.emptySet();

		private void multiplayer(final MultiplayerMode mode, final String server) {
			List<String> servers = Collections.singletonList(server);
			this.rules = new SceneRules(true, true, false, false, mode, servers);
		}

		@Override
		public boolean enabled() {
			return this.enabled;
		}

		@Override
		public void setEnabled(final boolean enabled) {
			this.enabled = enabled;
		}

		@Override
		public SceneRules sceneRules() {
			return this.rules;
		}

		@Override
		public Choices choices() {
			return ALL_NEW;
		}

		@Override
		public OptionValues options() {
			return this.options;
		}

		@Override
		public boolean followsServer(final Feature feature) {
			return !this.declined.contains(feature);
		}
	}
}
