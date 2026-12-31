package com.urntt.version.water;

/** A chunk that knows which version of {@link WaterLight} its light is worked out with. */
public interface LitChunk {
	boolean version$hasNewerLight();

	void version$setNewerLight(boolean isNewer);
}
