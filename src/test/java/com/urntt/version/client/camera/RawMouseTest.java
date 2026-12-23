package com.urntt.version.client.camera;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RawMouseTest {
	private static final long SEARCH_AGAIN = 5000;

	private final List<RawMouse.Device> found = new ArrayList<>();
	private int searches;
	private final RawMouse mouse = new RawMouse(() -> {
		this.searches++;
		return new ArrayList<>(this.found);
	}, Runnable::run);
	private final FakeMouse first = new FakeMouse();
	private final FakeMouse second = new FakeMouse();

	/** The first update looks for mice, and the second one starts to read them. */
	@BeforeEach
	void findMice() {
		this.found.addAll(Arrays.asList(this.first, this.second));
		assertEquals("4 -2", this.update(4, -2, 0), "the cursor should count until the mice are found");
		assertEquals("0 0", this.update(0, 0, 1));
		assertEquals(1, this.searches);
	}

	@Test
	void theMovementOfEveryMouseCountsInsteadOfTheCursors() {
		this.first.move(10, 3);
		this.first.move(2, 0);
		this.second.move(-1, 1);
		assertEquals("11 -4", this.update(30, -9, 2), "up counts as positive");
		assertEquals("0 0", this.update(5, 5, 3), "each movement counts once");
	}

	@Test
	void movementDuringAPauseDoesNotCount() {
		this.mouse.pause();
		this.first.move(100, 100);
		assertEquals("0 0", this.update(0, 0, 2));
		this.first.move(1, 0);
		assertEquals("1 0", this.update(0, 0, 3));
	}

	@Test
	void theCursorCountsWhileTheMiceAreSilent() {
		assertEquals("0 0", this.update(20, 10, 2), "the mice may report the movement a little later");
		assertEquals("20 0", this.update(20, 0, 3), "mice that say nothing are the wrong ones");
		FakeMouse other = new FakeMouse();
		this.found.add(other);
		assertEquals("1 0", this.update(1, 0, SEARCH_AGAIN), "it should look again after a while");
		assertEquals(2, this.searches);
		other.move(7, 0);
		assertEquals("7 0", this.update(3, 0, SEARCH_AGAIN + 1));
		assertEquals("0 0", this.update(3, 0, SEARCH_AGAIN + 2), "the mice are heard again");
	}

	@Test
	void aMouseThatIsGoneIsLeftOut() {
		this.first.gone = true;
		this.second.move(5, 0);
		assertEquals("5 0", this.update(0, 0, 2));
		assertEquals(1, this.first.pollsAfterGone);
		this.update(0, 0, 3);
		assertEquals(1, this.first.pollsAfterGone);
		this.second.gone = true;
		this.found.clear();
		assertEquals("3 4", this.update(3, 4, 4), "the cursor should count without any mouse");
		assertEquals(1, this.searches, "it should not look again right away");
		this.update(0, 0, SEARCH_AGAIN);
		this.update(0, 0, SEARCH_AGAIN + 1);
		assertEquals(2, this.searches);
	}

	@Test
	void theCursorCountsWhereMiceCannotBeRead() {
		RawMouse unreadable = new RawMouse(() -> {
			throw new UnsatisfiedLinkError("no jinput");
		}, Runnable::run);
		unreadable.update(3, 1, 0);
		unreadable.update(5, -1, 1);
		assertEquals("5 -1", unreadable.deltaX() + " " + unreadable.deltaY());
		RawMouse none = new RawMouse(Collections::emptyList, Runnable::run);
		none.update(3, 1, 0);
		none.update(2, 2, 1);
		assertEquals("2 2", none.deltaX() + " " + none.deltaY());
	}

	private String update(final int cursorX, final int cursorY, final long millis) {
		this.mouse.update(cursorX, cursorY, millis);
		return this.mouse.deltaX() + " " + this.mouse.deltaY();
	}

	private static final class FakeMouse implements RawMouse.Device {
		private final Deque<int[]> movements = new ArrayDeque<>();
		private boolean gone;
		private int pollsAfterGone;
		private int x;
		private int y;

		void move(final int right, final int towardsPlayer) {
			this.movements.add(new int[] {right, towardsPlayer});
		}

		@Override
		public boolean poll() {
			if (this.gone) {
				this.pollsAfterGone++;
				return false;
			}
			this.x = 0;
			this.y = 0;
			for (int[] movement : this.movements) {
				this.x += movement[0];
				this.y += movement[1];
			}
			this.movements.clear();
			return true;
		}

		@Override
		public int x() {
			return this.x;
		}

		@Override
		public int y() {
			return this.y;
		}
	}
}
