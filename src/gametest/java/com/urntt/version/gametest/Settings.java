package com.urntt.version.gametest;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import java.util.function.Consumer;

/** Changes the mod's settings from the test thread. */
final class Settings {
	private Settings() {
	}

	/** Changes the mod's own settings on the client thread. */
	static void configure(final ClientGameTestContext context, final Consumer<VersionConfig> change) {
		context.runOnClient(client -> change.accept(ClientProxy.config()));
	}

	/** The same for tasks that already run on the client thread. */
	static void configureNow(final Consumer<VersionConfig> change) {
		change.accept(ClientProxy.config());
	}

	/** Chooses the player's own version of {@code feature}. */
	static void choose(final ClientGameTestContext context, final Feature feature, final GameVersion version) {
		configure(context, config -> config.setVersion(feature, version));
	}

	/** The same for tasks that already run on the client thread. */
	static void chooseNow(final Feature feature, final GameVersion version) {
		ClientProxy.config().setVersion(feature, version);
	}
}
