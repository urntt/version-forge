package com.urntt.version.advancement;

import java.util.HashSet;
import java.util.Set;

/**
 * Which advancements a player sees, as in 26.4.1 ({@code AdvancementVisibilityEvaluator}): those that they have and what
 * leads there, and what is at most two steps behind one that they have. A hidden one hides what is behind it, too.
 */
final class Visibility {
	private static final int STEPS = 2;

	private final Progress progress;
	private final Set<Advancement> visible = new HashSet<>();

	private Visibility(final Progress progress) {
		this.progress = progress;
	}

	static Set<Advancement> of(final AdvancementTree tree, final Progress progress) {
		Visibility visibility = new Visibility(progress);
		// Nothing is near a root that nobody has.
		tree.roots().forEach(root -> visibility.walk(root, STEPS + 1));
		return visibility.visible;
	}

	/** Answers with whether it or something behind it is done. {@code steps} is how far the last one is that is done. */
	private boolean walk(final Advancement advancement, final int steps) {
		boolean isDone = this.progress.isDone(advancement);
		boolean ends = advancement.display() == null || !isDone && advancement.display().isHidden;
		int own = ends ? STEPS + 1 : isDone ? 0 : steps;
		boolean leadsToDone = isDone;
		for (Advancement child : advancement.children()) {
			leadsToDone |= this.walk(child, own + 1);
		}
		if (advancement.display() != null && (leadsToDone || own <= STEPS)) {
			this.visible.add(advancement);
		}
		return leadsToDone;
	}
}
