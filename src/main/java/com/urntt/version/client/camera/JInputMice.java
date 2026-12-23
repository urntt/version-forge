package com.urntt.version.client.camera;

import java.util.ArrayList;
import java.util.List;
import net.java.games.input.Component;
import net.java.games.input.Controller;
import net.java.games.input.ControllerEnvironment;
import net.java.games.input.RawInputEnvironmentPlugin;
import net.minecraft.util.Util;

/** The mice JInput 2.0.5 can read, which comes with Minecraft 1.8.9 but which the game itself does not use. */
final class JInputMice {
	/** JInput keeps this many reports between two frames, and drops the rest; its own 32 are too few for fast mice. */
	private static final int REPORTS = 4096;

	private JInputMice() {
	}

	static List<RawMouse.Device> find() {
		List<RawMouse.Device> mice = new ArrayList<>();
		for (Controller controller : controllers()) {
			Component x = controller.getComponent(Component.Identifier.Axis.X);
			Component y = controller.getComponent(Component.Identifier.Axis.Y);
			if (controller.getType() == Controller.Type.MOUSE && x != null && y != null && x.isRelative() && y.isRelative()) {
				controller.setEventQueueSize(REPORTS);
				mice.add(new Mouse(controller, x, y));
			}
		}
		return mice;
	}

	/**
	 * On Windows only what its raw input reports, which JInput's default does not limit itself to: it also opens the
	 * joysticks. A new one each time, because it only looks for devices once.
	 */
	private static Controller[] controllers() {
		return Util.getOSType() == Util.EnumOS.WINDOWS ? new RawInputEnvironmentPlugin().getControllers()
				: ControllerEnvironment.getDefaultEnvironment().getControllers();
	}

	private static final class Mouse implements RawMouse.Device {
		private final Controller controller;
		private final Component x;
		private final Component y;

		private Mouse(final Controller controller, final Component x, final Component y) {
			this.controller = controller;
			this.x = x;
			this.y = y;
		}

		@Override
		public boolean poll() {
			return this.controller.poll();
		}

		@Override
		public int x() {
			return Math.round(this.x.getPollData());
		}

		@Override
		public int y() {
			return Math.round(this.y.getPollData());
		}
	}
}
