package com.urntt.version.client.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.network.MovePayload;
import java.util.Collections;
import net.minecraft.util.Vec3;
import org.junit.jupiter.api.Test;

class StepQueueTest {
	private static final double PRECISION = 1.0E-6;

	private final StepQueue queue = new StepQueue();

	private static Place at(final double x, final float yaw) {
		return new Place(x, 0.0, 0.0, yaw, 0.0F);
	}

	private void add(final double from, final double to, final int ticks, final int within) {
		this.queue.add(at(from, 0.0F), Collections.emptyList(), at(to, 0.0F), ticks, within);
	}

	@Test
	void goesEvenlyAndEnds() {
		assertFalse(this.queue.isActive());
		this.add(1.0, 4.0, 3, 3);
		assertEquals(2.0, this.queue.advance().x(), PRECISION);
		assertEquals(3.0, this.queue.advance().x(), PRECISION);
		assertTrue(this.queue.isActive());
		assertEquals(4.0, this.queue.advance().x());
		assertFalse(this.queue.isActive());
	}

	@Test
	void hurriesWhenMoreIsLeft() {
		this.add(0.0, 1.0, 3, 3);
		this.add(0.0, 0.0, 3, 3);
		// 6 ticks of way in 3: to the end of the first step in 1.5, and back.
		assertEquals(2.0 / 3.0, this.queue.advance().x(), PRECISION);
		assertEquals(2.0 / 3.0, this.queue.advance().x(), PRECISION);
		assertEquals(0.0, this.queue.advance().x(), PRECISION);
	}

	@Test
	void staysOnItsWayWhenToldTheSameAgain() {
		this.add(0.0, 1.0, 2, 2);
		assertEquals(0.5, this.queue.advance().x(), PRECISION);
		this.add(0.5, 1.0, 2, 2);
		assertEquals(1.0, this.queue.advance().x(), PRECISION);
		assertFalse(this.queue.isActive());
	}

	@Test
	void turnsTheShortWayEvenlyAlongTheSteps() {
		this.queue.add(at(0.0, 170.0F), Collections.singletonList(new MovePayload.Step(new Vec3(5.0, 0.0, 0.0), 1)), at(0.0, -160.0F), 2, 3);
		Place first = this.queue.advance();
		assertEquals(5.0, first.x(), PRECISION);
		assertEquals(180.0F, first.yaw(), 1.0E-3F);
		Place second = this.queue.advance();
		assertEquals(2.5, second.x(), PRECISION);
		assertEquals(190.0F, second.yaw(), 1.0E-3F);
		assertEquals(-160.0F, this.queue.advance().yaw());
	}

	@Test
	void startsWhereTheEntityIsAfterClearing() {
		this.add(0.0, 8.0, 3, 3);
		this.queue.advance();
		this.queue.clear();
		assertFalse(this.queue.isActive());
		this.add(20.0, 23.0, 3, 3);
		assertEquals(21.0, this.queue.advance().x(), PRECISION);
	}
}
