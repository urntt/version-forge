package com.urntt.version.client.toast;

import net.minecraft.client.Minecraft;

/** What one of the {@link Toasts} tells. */
public interface Toast {
	/**
	 * Asked in every frame.
	 *
	 * @param stayed for how many milliseconds it has been there as a whole
	 * @return whether it may stay
	 */
	boolean stays(long stayed);

	/** Draws it with its upper left corner in the middle of the coordinates. */
	void draw(Minecraft client, long stayed);

	/** A sound event that belongs to its arrival, or null. */
	default String sound() {
		return null;
	}
}
