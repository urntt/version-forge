package com.urntt.version.client.sky;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;

/** {@link Features#CLOUD_HEIGHT}: how high the clouds are. */
public final class CloudHeight {
	public static final double OLDER = 128.0;
	private static final float NEWER = 192.0F;

	private CloudHeight() {
	}

	/** The height of clouds that the world has at {@code height}, which stays if another mod has chosen it. */
	public static float of(final float height) {
		return height == OLDER && VersionRules.client(Features.CLOUD_HEIGHT) == GameVersion.V26_4_1 ? NEWER : height;
	}
}
