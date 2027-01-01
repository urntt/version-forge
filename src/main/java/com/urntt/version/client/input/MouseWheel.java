package com.urntt.version.client.input;

import com.urntt.version.client.option.NewerOption;
import org.lwjgl.input.Mouse;

/**
 * How far the wheel of the mouse scrolls, as in 26.4.1 ({@code MouseHandler.onScroll} and {@code ScrollWheelHandler}): each
 * event counts as much as the wheel or the touchpad moved, or as a whole step with {@link NewerOption#DISCRETE_SCROLLING},
 * times {@link NewerOption#SCROLL_SENSITIVITY}. 1.8.9 takes every event for one step.
 */
public final class MouseWheel {
	/** What LWJGL answers for one notch of an ordinary wheel. */
	private static final double NOTCH = 120.0;

	/** What has been scrolled since the last whole step. */
	private double rest;

	/** Whether the options leave the wheel as it is in 1.8.9. */
	public static boolean isUsual() {
		return NewerOption.DISCRETE_SCROLLING.isOn() && NewerOption.SCROLL_SENSITIVITY.value() == NewerOption.SCROLL_SENSITIVITY.defaultValue();
	}

	/** How many steps the wheel scrolls in the current event, also parts of one. Up is more than 0. */
	public static double turned() {
		return turned(Mouse.getEventDWheel());
	}

	static double turned(final int moved) {
		return (NewerOption.DISCRETE_SCROLLING.isOn() ? Math.signum(moved) : moved / NOTCH) * NewerOption.SCROLL_SENSITIVITY.share();
	}

	/** How many whole steps the events up to the current one add up to, where nothing can scroll by a part of one. */
	public int steps() {
		return this.steps(Mouse.getEventDWheel());
	}

	int steps(final int moved) {
		if (moved == 0) {
			return 0;
		}
		double turned = turned(moved);
		if (Math.signum(turned) != Math.signum(this.rest)) {
			this.rest = 0.0;
		}
		this.rest += turned;
		int steps = (int) this.rest;
		this.rest -= steps;
		return steps;
	}
}
