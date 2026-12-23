package com.urntt.version.feature;

/** Features for the tests, which should not depend on which real features exist. */
public final class TestFeatures {
	public static final Feature DISPLAY = Feature.of("test_display", Category.CAMERA, Kind.DISPLAY);
	public static final Feature CLIENT_FEEL = Feature.of("test_client_feel", Category.MOVEMENT, Kind.CLIENT_FEEL);
	public static final Feature SERVER_RULE = Feature.ofAll("test_server_rule", Category.SERVER_RULES, Kind.SERVER_RULE);

	private TestFeatures() {
	}
}
