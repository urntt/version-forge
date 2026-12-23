package com.urntt.version.client.camera;

import com.urntt.version.VersionMod;
import com.urntt.version.feature.Features;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * {@link Features#MOUSE_INPUT}: the mouse as 26.4.1 reads it, which reports its own movement. Vanilla measures how far the
 * system's cursor moved, so the system's pointer speed and acceleration apply. See {@code docs/behavior.md}.
 *
 * <p>Where the mice cannot be read, the cursor's movement counts as in vanilla. It also shows when a mouse was plugged in
 * later: the cursor moves, but no known mouse does.
 */
public final class RawMouse {
	/** A mouse that can be read directly. */
	interface Device {
		/** Reads what the mouse has reported since the last call. Returns false once it is gone. */
		boolean poll();

		/** How far the mouse moved to the right. */
		int x();

		/** How far the mouse moved towards the player. */
		int y();
	}

	/** How far the cursor may move without a word from the mice before they are taken for the wrong ones. */
	private static final int UNHEARD_PIXELS = 50;
	/** How often to look for other mice at most. */
	private static final long SEARCH_MILLIS = 5000;
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);

	private final Supplier<List<Device>> finder;
	private final Executor searcher;
	/** Set by the searcher. */
	private volatile List<Device> devices = Collections.emptyList();
	private boolean searched;
	private long lastSearch;
	/** Whether the mice may have reported movement that nobody took. */
	private boolean paused = true;
	private int unheard;
	private int deltaX;
	private int deltaY;

	/**
	 * @param finder finds the mice, on a thread of {@code searcher}, as this takes a while
	 */
	RawMouse(final Supplier<List<Device>> finder, final Executor searcher) {
		this.finder = finder;
		this.searcher = searcher;
	}

	/** Reads the mice through JInput, which comes with the game. */
	public static RawMouse create() {
		return new RawMouse(JInputMice::find, search -> {
			Thread thread = new Thread(search, "version mouse search");
			thread.setDaemon(true);
			thread.start();
		});
	}

	/** The mouse does not turn the player for a while, so what it reports until it does again does not count. */
	public void pause() {
		this.paused = true;
	}

	/**
	 * Takes how far the mouse moved since the last call into {@link #deltaX()} and {@link #deltaY()}.
	 *
	 * @param cursorX how far the cursor moved to the right
	 * @param cursorY how far the cursor moved up
	 * @param millis the system's time
	 */
	public void update(final int cursorX, final int cursorY, final long millis) {
		int x = 0;
		int y = 0;
		List<Device> gone = new ArrayList<>();
		for (Device device : this.devices) {
			if (device.poll()) {
				x += device.x();
				y -= device.y();
			} else {
				gone.add(device);
			}
		}
		if (!gone.isEmpty()) {
			List<Device> left = new ArrayList<>(this.devices);
			left.removeAll(gone);
			this.devices = left;
		}
		boolean resumed = this.paused;
		this.paused = false;
		if (x != 0 || y != 0) {
			this.unheard = 0;
		} else {
			this.unheard += Math.abs(cursorX) + Math.abs(cursorY);
		}
		boolean unknown = this.devices.isEmpty() || this.unheard >= UNHEARD_PIXELS;
		if (unknown) {
			this.search(millis);
		}
		boolean useCursor = unknown || resumed;
		this.deltaX = useCursor ? cursorX : x;
		this.deltaY = useCursor ? cursorY : y;
	}

	private void search(final long millis) {
		if (this.searched && millis - this.lastSearch < SEARCH_MILLIS) {
			return;
		}
		this.searched = true;
		this.lastSearch = millis;
		this.searcher.execute(() -> {
			try {
				List<Device> found = this.finder.get();
				LOGGER.info("Found {} mice to read directly", found.size());
				this.setDevices(found);
			} catch (RuntimeException | LinkageError e) {
				LOGGER.warn("Could not look for mice, so the cursor's movement counts", e);
			}
		});
	}

	/** The mice to read from now on. */
	void setDevices(final List<Device> found) {
		this.devices = found;
	}

	/** How far the mouse moved to the right. */
	public int deltaX() {
		return this.deltaX;
	}

	/** How far the mouse moved away from the player, as {@code MouseHelper.deltaY}. */
	public int deltaY() {
		return this.deltaY;
	}
}
