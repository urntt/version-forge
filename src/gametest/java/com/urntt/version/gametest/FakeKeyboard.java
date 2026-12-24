package com.urntt.version.gametest;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.InputImplementation;

/** A keyboard that the test plays on, below everything the game and its mods read the keys with. */
final class FakeKeyboard {
	private static final String FIELD = "implementation";
	/** The key, whether it is pressed, its character, the time, and whether it repeats. */
	private static final int EVENT_BYTES = 18;

	/** The key of typed letters, which does nothing. Without one, 1.8.9 takes the letter's number for a key. */
	private static final int LETTER_KEY = Keyboard.KEY_UNLABELED;

	/** Used on the client thread only. */
	private static final Set<Integer> HELD = new HashSet<>();
	private static final Queue<int[]> EVENTS = new ArrayDeque<>();

	private FakeKeyboard() {
	}

	private static void install() {
		InputImplementation real = (InputImplementation) Internals.get(null, Keyboard.class, FIELD);
		if (Proxy.isProxyClass(real.getClass())) {
			return;
		}
		Internals.set(null, Keyboard.class, FIELD, Proxy.newProxyInstance(FakeKeyboard.class.getClassLoader(),
				new Class<?>[] {InputImplementation.class}, (proxy, method, arguments) -> {
					Object result;
					try {
						result = method.invoke(real, arguments);
					} catch (InvocationTargetException e) {
						throw e.getCause();
					}
					if (method.getName().equals("pollKeyboard")) {
						HELD.forEach(key -> ((ByteBuffer) arguments[0]).put(key, (byte) 1));
					} else if (method.getName().equals("readKeyboard")) {
						write((ByteBuffer) arguments[0]);
					}
					return result;
				}));
	}

	private static void write(final ByteBuffer buffer) {
		while (!EVENTS.isEmpty() && buffer.remaining() >= EVENT_BYTES) {
			int[] event = EVENTS.poll();
			buffer.putInt(event[0]).put((byte) event[1]).putInt(event[2]).putLong(System.nanoTime()).put((byte) 0);
		}
	}

	/** Presses a key and keeps it down. The game sees it in its next tick or the one after. */
	static void press(final ClientGameTestContext context, final int key) {
		change(context, key, true);
	}

	static void release(final ClientGameTestContext context, final int key) {
		change(context, key, false);
	}

	/** Presses and releases a key while others may be held. */
	static void tap(final ClientGameTestContext context, final int key) {
		press(context, key);
		release(context, key);
	}

	/** Writes a text, in one tick. */
	static void type(final ClientGameTestContext context, final String text) {
		context.runOnClient(client -> {
			install();
			text.chars().forEach(letter -> EVENTS.add(new int[] {LETTER_KEY, 1, letter}));
		});
		context.waitForFrames(1);
		context.waitTicks(1);
	}

	private static void change(final ClientGameTestContext context, final int key, final boolean isPressed) {
		context.runOnClient(client -> {
			install();
			if (isPressed) {
				HELD.add(key);
			} else {
				HELD.remove(key);
			}
			EVENTS.add(new int[] {key, isPressed ? 1 : 0, 0});
		});
		// The game polls the keyboard at the end of a frame, and reads it at the start of a tick.
		context.waitForFrames(1);
		context.waitTicks(2);
	}
}
