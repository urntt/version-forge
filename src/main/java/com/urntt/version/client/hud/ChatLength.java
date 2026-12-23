package com.urntt.version.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;

/** {@link Features#CHAT_LENGTH}. A server disconnects players who send more than it takes, so it has to be known to take more. */
public final class ChatLength {
	private static final int NEWER = 256;

	private ChatLength() {
	}

	public static int allowed(final int vanilla) {
		return VersionRules.client(Features.CHAT_LENGTH) == GameVersion.V26_4_1
				&& ClientProxy.controller().isServers(Features.CHAT_LENGTH, GameVersion.V26_4_1) ? NEWER : vanilla;
	}
}
