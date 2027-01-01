package com.urntt.version.gametest;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Queue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.InputImplementation;

/** A mouse that the test uses in screens, below everything the game and its mods read it with. */
final class FakeMouse {
	private static final String FIELD = "implementation";
	/** The button, whether it is pressed, the place or movement, the wheel, and the time. */
	private static final int EVENT_BYTES = 22;
	private static final int NO_BUTTON = -1;
	private static final int WHEEL_STEP = 120;

	/** Used on the client thread only. */
	private static final Queue<int[]> EVENTS = new ArrayDeque<>();

	private FakeMouse() {
	}

	private static void install() {
		InputImplementation real = (InputImplementation) Internals.get(null, Mouse.class, FIELD);
		if (Proxy.isProxyClass(real.getClass())) {
			return;
		}
		Internals.set(null, Mouse.class, FIELD, Proxy.newProxyInstance(FakeMouse.class.getClassLoader(),
				new Class<?>[] {InputImplementation.class}, (proxy, method, arguments) -> {
					Object result;
					try {
						result = method.invoke(real, arguments);
					} catch (InvocationTargetException e) {
						throw e.getCause();
					}
					if (method.getName().equals("readMouse")) {
						write((ByteBuffer) arguments[0]);
					}
					return result;
				}));
	}

	private static void write(final ByteBuffer buffer) {
		while (!EVENTS.isEmpty() && buffer.remaining() >= EVENT_BYTES) {
			int[] event = EVENTS.poll();
			buffer.put((byte) event[0]).put((byte) event[1]).putInt(event[2]).putInt(event[3]).putInt(event[4]).putLong(System.nanoTime());
		}
	}

	/** Clicks at a place on the screen, given in the interface's own pixels from its upper left corner. */
	static void click(final ClientGameTestContext context, final int x, final int y) {
		send(context, x, y, 0, true, 0);
		send(context, x, y, 0, false, 0);
	}

	static void rightClick(final ClientGameTestContext context, final int x, final int y) {
		send(context, x, y, 1, true, 0);
		send(context, x, y, 1, false, 0);
	}

	/** Presses and releases any button, while no screen is open. */
	static void tap(final ClientGameTestContext context, final int button) {
		send(context, 0, 0, button, true, 0);
		send(context, 0, 0, button, false, 0);
	}

	/** Drags with the left button from {@code fromY} to each of {@code toY}. */
	static void drag(final ClientGameTestContext context, final int x, final int fromY, final int... toY) {
		send(context, x, fromY, 0, true, 0);
		for (int y : toY) {
			send(context, x, y, NO_BUTTON, false, 0);
		}
		send(context, x, toY[toY.length - 1], 0, false, 0);
	}

	/** Turns the wheel, away from the player if {@code steps} is above 0. */
	static void turnWheel(final ClientGameTestContext context, final int x, final int y, final int steps) {
		send(context, x, y, NO_BUTTON, false, steps * WHEEL_STEP);
	}

	/** Moves the wheel by {@code parts} of what an ordinary one moves at once, which is {@value #WHEEL_STEP}. */
	static void turnWheelPartly(final ClientGameTestContext context, final int x, final int y, final int parts) {
		send(context, x, y, NO_BUTTON, false, parts);
	}

	/** Moves the wheel for something that reads the mouse itself while it is drawn. */
	static void turnWheelNow(final int parts) {
		install();
		EVENTS.add(new int[] {NO_BUTTON, 0, 0, 0, parts});
		Mouse.poll();
	}

	private static void send(final ClientGameTestContext context, final int x, final int y, final int button, final boolean isPressed,
			final int wheel) {
		context.runOnClient(client -> {
			install();
			GuiScreen screen = client.currentScreen;
			// Without a screen, the place does not matter.
			EVENTS.add(new int[] {button, isPressed ? 1 : 0, screen == null ? 0 : middle(x, client.displayWidth, screen.width),
					screen == null ? 0 : client.displayHeight - 1 - middle(y, client.displayHeight, screen.height), wheel});
		});
		// The game polls the mouse at the end of a frame, and screens read it at the start of a tick.
		context.waitForFrames(1);
		context.waitTicks(2);
	}

	/** The middle of what one pixel of the interface covers in the window. */
	private static int middle(final int place, final int pixels, final int scaledPixels) {
		return (int) ((place + 0.5) * pixels / scaledPixels);
	}
}
