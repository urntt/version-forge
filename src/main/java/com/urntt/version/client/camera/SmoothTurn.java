package com.urntt.version.client.camera;

/**
 * How 26.4.1's cinematic camera follows the mouse along one axis ({@code SmoothDouble}): it adds up how far the mouse
 * turned the view, and in every frame goes on by the frame's share of what is left, limited so that it speeds up over a
 * few frames.
 */
final class SmoothTurn {
	private double total;
	private double followed;
	private double limit;

	/**
	 * Adds the {@code turn} of the mouse since the last frame.
	 *
	 * @param share what part of the way a frame goes
	 * @return how far the view turns in this frame
	 */
	double next(final double turn, final double share) {
		this.total += turn;
		double left = this.total - this.followed;
		double newLimit = (this.limit + left) / 2.0;
		boolean limited = left > 0.0 ? left > this.limit : left < this.limit;
		double step = (left != 0.0 && limited ? newLimit : left) * share;
		this.limit = newLimit;
		this.followed += step;
		return step;
	}

	void clear() {
		this.total = 0.0;
		this.followed = 0.0;
		this.limit = 0.0;
	}
}
