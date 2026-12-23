package com.urntt.version.client.camera;

import java.util.Collections;

/** Gives the game a mouse that reports what a test tells it. */
public final class RawMouseAccess {
	private RawMouseAccess() {
	}

	/** Replaces the mice {@code mouse} reads by one that reports this movement once. */
	public static void report(final RawMouse mouse, final int right, final int towardsPlayer) {
		mouse.setDevices(Collections.singletonList(new RawMouse.Device() {
			private int polls;

			@Override
			public boolean poll() {
				this.polls++;
				return true;
			}

			@Override
			public int x() {
				return this.polls == 1 ? right : 0;
			}

			@Override
			public int y() {
				return this.polls == 1 ? towardsPlayer : 0;
			}
		}));
	}

	public static void removeMice(final RawMouse mouse) {
		mouse.setDevices(Collections.emptyList());
	}
}
