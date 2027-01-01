package com.urntt.version.client.camera;

import com.urntt.version.client.option.NewerOption;
import net.minecraft.util.MouseHelper;

/** How the mouse turns the view. */
public final class MouseTurn {
	private MouseTurn() {
	}

	/** How far the mouse has moved from side to side since the last frame, against {@link NewerOption#INVERT_MOUSE_X}. */
	public static int sideways(final MouseHelper mouse) {
		return NewerOption.INVERT_MOUSE_X.isOn() ? -mouse.deltaX : mouse.deltaX;
	}
}
