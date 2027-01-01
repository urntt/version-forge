package com.urntt.version.gametest;

import net.minecraft.util.MouseHelper;

/** A mouse that moves only when a test says so. */
final class ScriptedMouse extends MouseHelper {
	private int right;
	private int up;

	void move(final int newRight, final int newUp) {
		this.right = newRight;
		this.up = newUp;
	}

	@Override
	public void mouseXYChange() {
		this.deltaX = this.right;
		this.deltaY = this.up;
		this.move(0, 0);
	}
}
