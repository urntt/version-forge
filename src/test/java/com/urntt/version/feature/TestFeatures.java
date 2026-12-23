package com.urntt.version.feature;

/** Features for the tests, which should not depend on which real features exist. */
public final class TestFeatures {
	/** The protocol version that the newer behavior of the features below came with. */
	public static final int NEWER_SINCE = 393;

	public static final Feature DISPLAY = Feature.display("test_display", Category.CAMERA);
	public static final Feature CLIENT_FEEL = Feature.of("test_client_feel", Category.MOVEMENT, Kind.CLIENT_FEEL, NEWER_SINCE);
	public static final Feature SERVER_RULE = Feature.ofAll("test_server_rule", Category.SERVER_RULES, Kind.SERVER_RULE, NEWER_SINCE);
	public static final Feature LIKE_NEWEST = Feature.of("test_like_newest", Category.CAMERA, Kind.CLIENT_FEEL, NEWER_SINCE)
			.likeNewestIn(GameVersion.V1_7_10);

	private TestFeatures() {
	}
}
