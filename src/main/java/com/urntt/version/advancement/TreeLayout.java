package com.urntt.version.advancement;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Finds the places in a tree of advancements as 26.4.1 does ({@code TreeNodePosition}): what comes after something is one
 * step to the right of it, branches keep one place between them where they are closest, and everything is in the middle of
 * what comes after it.
 */
final class TreeLayout<T> {
	private final T node;
	private final List<TreeLayout<T>> branches;
	/** How far below the one that comes before it is. */
	private float offset;

	private TreeLayout(final T node, final Function<T, List<T>> following) {
		this.node = node;
		this.branches = following.apply(node).stream().map(next -> new TreeLayout<>(next, following)).collect(Collectors.toList());
		this.spread();
	}

	/** Tells {@code placer} where everything goes. {@code following} answers with what comes after something. */
	static <T> void arrange(final T root, final Function<T, List<T>> following, final Placer<T> placer) {
		TreeLayout<T> layout = new TreeLayout<>(root, following);
		layout.place(0, -layout.highest(0.0F), placer);
	}

	/** Moves each branch just below those before it. Those between it and the one that it touches share the room that this makes. */
	private void spread() {
		float[] shares = new float[this.branches.size()];
		for (int index = 1; index < shares.length; index++) {
			TreeLayout<T> branch = this.branches.get(index);
			branch.offset = this.branches.get(index - 1).offset + 1.0F;
			List<Float> upper = branch.edge(true);
			float shift = 0.0F;
			for (int step = 1; step < upper.size(); step++) {
				int before = this.lastWith(step, index);
				float gap = before < 0 ? 0.0F : this.branches.get(before).edge(false).get(step) + 1.0F - upper.get(step) - shift;
				if (gap > 0.0F) {
					shift += gap;
					for (int between = before + 1; between < index; between++) {
						shares[between] += gap * (between - before) / (index - before);
					}
				}
			}
			branch.offset += shift;
		}
		for (int index = 0; index < shares.length; index++) {
			this.branches.get(index).offset += shares[index];
		}
		if (shares.length > 0) {
			float middle = (this.branches.get(0).offset + this.branches.get(shares.length - 1).offset) / 2.0F;
			this.branches.forEach(branch -> branch.offset -= middle);
		}
	}

	/** The last branch before {@code index} that goes on for so many steps, or -1. */
	private int lastWith(final int step, final int index) {
		int before = index - 1;
		while (before >= 0 && this.branches.get(before).edge(false).size() <= step) {
			before--;
		}
		return before;
	}

	/** The highest or lowest place at each step from here on, from the one that comes before. */
	private List<Float> edge(final boolean isUpper) {
		List<Float> edge = new ArrayList<>();
		edge.add(this.offset);
		for (TreeLayout<T> branch : this.branches) {
			List<Float> ofBranch = branch.edge(isUpper);
			for (int step = 0; step < ofBranch.size(); step++) {
				float place = this.offset + ofBranch.get(step);
				if (step + 1 == edge.size()) {
					edge.add(place);
				} else {
					edge.set(step + 1, isUpper ? Math.min(edge.get(step + 1), place) : Math.max(edge.get(step + 1), place));
				}
			}
		}
		return edge;
	}

	private float highest(final float above) {
		float own = above + this.offset;
		return this.branches.stream().map(branch -> branch.highest(own)).reduce(own, Math::min);
	}

	private void place(final int step, final float above, final Placer<T> placer) {
		placer.place(this.node, step, above + this.offset);
		this.branches.forEach(branch -> branch.place(step + 1, above + this.offset, placer));
	}

	/** Hears where something goes. */
	@FunctionalInterface
	interface Placer<T> {
		void place(T node, int step, float y);
	}
}
