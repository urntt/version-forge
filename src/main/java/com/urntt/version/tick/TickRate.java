package com.urntt.version.tick;

/** How fast a world moves, and whether it does at all ({@code TickRateManager}). Each side has one. */
public class TickRate {
	/** Ticks per second. */
	public static final float NORMAL = 20.0F;

	private float rate = NORMAL;
	private boolean isFrozen;
	/** How many more ticks a frozen world moves. */
	private int steps;
	private boolean runs = true;

	/** Called at the start of each tick. */
	public void tick() {
		this.runs = !this.isFrozen || this.steps > 0;
		if (this.steps > 0) {
			this.steps--;
		}
	}

	/** Whether the world moves in this tick. */
	public final boolean runs() {
		return this.runs;
	}

	public final float rate() {
		return this.rate;
	}

	public final boolean isFrozen() {
		return this.isFrozen;
	}

	public final int steps() {
		return this.steps;
	}

	public final boolean isNormal() {
		return this.rate == NORMAL && !this.isFrozen && this.runs;
	}

	/** Applies from the next tick on. */
	public void set(final float newRate, final boolean freezes, final int stepsWhileFrozen) {
		this.rate = newRate;
		this.isFrozen = freezes;
		this.steps = stepsWhileFrozen;
	}
}
