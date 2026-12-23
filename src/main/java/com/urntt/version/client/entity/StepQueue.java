package com.urntt.version.client.entity;

import com.urntt.version.network.MovePayload;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * The way a player or mob still has to go to where the server says it is, as 26.4.1 follows it
 * ({@code SteppedInterpolationHandler}): every position the server told is one step of the way, which takes its time, and
 * all steps together are gone within a few ticks after the last one was told.
 */
public final class StepQueue {
	private final Deque<Step> steps = new ArrayDeque<>();
	private Place place = new Place(0.0, 0.0, 0.0, 0.0F, 0.0F);
	private Place target = this.place;
	private double weight;
	private int ticksLeft;

	/**
	 * Adds steps to the end of the way.
	 *
	 * @param from    where the entity is
	 * @param between where it was on the way to {@code to}
	 * @param to      where the server says it is
	 * @param ticks   how long the entity took for the last step
	 * @param within  in how many ticks the whole way is to be gone
	 */
	public void add(final Place from, final List<MovePayload.Step> between, final Place to, final int ticks, final int within) {
		if (this.isActive() && to.equals(this.target)) {
			return;
		}
		if (!this.isActive()) {
			this.place = from;
			this.target = from;
		}
		// It turns evenly along the steps.
		int all = ticks + between.stream().mapToInt(MovePayload.Step::ticks).sum();
		int gone = 0;
		for (MovePayload.Step step : between) {
			gone += step.ticks();
			this.add(this.target.turnedTowards(to, (float) gone / all).at(step.position()), step.ticks());
		}
		this.add(to, ticks);
		this.target = to;
		this.ticksLeft = within;
	}

	private void add(final Place to, final int ticks) {
		this.steps.add(new Step(to, ticks));
		this.weight += ticks;
	}

	/** Goes the part of the way for this tick, and returns where that leads. */
	public Place advance() {
		double part = this.weight / this.ticksLeft;
		this.weight -= part;
		this.ticksLeft--;
		if (this.ticksLeft == 0) {
			this.place = this.target;
			this.clear();
			return this.place;
		}
		Step step = this.steps.getFirst();
		while (part >= step.weight) {
			part -= step.weight;
			this.place = step.to;
			this.steps.removeFirst();
			step = this.steps.getFirst();
		}
		this.place = this.place.towards(step.to, (float) (part / step.weight));
		step.weight -= part;
		return this.place;
	}

	/** Whether there is any way left. */
	public boolean isActive() {
		return this.ticksLeft > 0;
	}

	/** The end of the way. */
	public Place target() {
		return this.target;
	}

	public void clear() {
		this.steps.clear();
		this.weight = 0.0;
		this.ticksLeft = 0;
	}

	private static final class Step {
		private final Place to;
		private double weight;

		private Step(final Place to, final double weight) {
			this.to = to;
			this.weight = weight;
		}
	}
}
