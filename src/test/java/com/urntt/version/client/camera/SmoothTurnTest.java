package com.urntt.version.client.camera;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SmoothTurnTest {
	private static final double EXACT = 1.0E-12;

	@Test
	void theViewStartsInTheFrameOfTheMovementAndSpeedsUp() {
		SmoothTurn turn = new SmoothTurn();
		// Half of what is left, then the average of that limit and what is left, each times the frame's share.
		double first = turn.next(10.0, 0.1);
		assertEquals(5.0 * 0.1, first, EXACT);
		double left = 10.0 - first;
		double second = turn.next(0.0, 0.1);
		assertEquals((5.0 + left) / 2.0 * 0.1, second, EXACT);
		assertTrue(second > first);
	}

	@Test
	void theViewGoesAllTheWayAndSlowsDown() {
		SmoothTurn turn = new SmoothTurn();
		double followed = turn.next(-10.0, 0.1);
		double last = 0.0;
		for (int frame = 0; frame < 200; frame++) {
			last = turn.next(0.0, 0.1);
			followed += last;
		}
		assertEquals(-10.0, followed, 1.0E-6);
		assertEquals(0.0, last, 1.0E-6);
	}

	@Test
	void clearingForgetsWhatIsLeft() {
		SmoothTurn turn = new SmoothTurn();
		turn.next(10.0, 0.1);
		turn.clear();
		assertEquals(0.0, turn.next(0.0, 0.1), EXACT);
	}
}
