package com.urntt.version.client.option;

/** A section of a chunk that the client draws, and that knows when it got its blocks. */
public interface FadingSection {
	/** When this section was seen for the first time where it is now, as of {@code Minecraft.getSystemTime}, or 0 if it was not. */
	long version$shownSince();
}
