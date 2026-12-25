package com.urntt.version.command;

/** Counts on whom a command had an effect, because newer commands name the only one, but only tell how many several are. */
public final class Tally {
	private Object only;
	private int count;
	private int total;

	/** @param effect 0 if there was none */
	public void add(final Object name, final int effect) {
		if (effect != 0) {
			this.total += effect;
			this.count++;
			this.only = name;
		}
	}

	public void add(final Object name, final boolean hasEffect) {
		this.add(name, hasEffect ? 1 : 0);
	}

	public boolean isEmpty() {
		return this.count == 0;
	}

	public boolean isOne() {
		return this.count == 1;
	}

	/** The name of the only one, or how many there are. */
	public Object subject() {
		return this.isOne() ? this.only : this.count;
	}

	/** All effects together, which is also what most commands answer with. */
	public int total() {
		return this.total;
	}
}
