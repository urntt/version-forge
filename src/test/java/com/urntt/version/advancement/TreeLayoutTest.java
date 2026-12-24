package com.urntt.version.advancement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The expected places come from 26.4.1's own code. */
class TreeLayoutTest {
	@Test
	void everythingIsInTheMiddleOfWhatFollows() {
		assertPlaces("0.0");
		assertPlaces("0.5(0.0 1.0)");
		assertPlaces("1.0(1.0(1.0(0.0 1.0 2.0)))");
	}

	@Test
	void branchesShareTheRoomThatALargeOneNeeds() {
		assertPlaces("2.5(1.0(0.0 1.0 2.0) 2.5 4.0(3.0 4.0 5.0))");
		assertPlaces("1.5(0.0 1.0(1.0) 2.0 3.0)");
		assertPlaces("2.75(1.0(1.0) 2.5(2.0(1.5(1.0(1.0(0.0 1.0 2.0)) 2.0) 2.5) 3.0) 4.5(4.0 5.0))");
		assertPlaces("3.25(1.5(0.0 1.0(0.5(0.5(0.0 1.0)) 1.5(1.5)) 2.0 3.0(3.0)) 5.0(4.0 5.0 6.0))");
	}

	private static void assertPlaces(final String expected) {
		Node root = parse(expected, new int[1], 0);
		TreeLayout.arrange(root, node -> node.following, (node, step, y) -> {
			assertEquals(node.expectedStep, step);
			node.y = y;
		});
		assertEquals(expected, root.toString());
	}

	/** Reads the shape of a tree from {@code next[0]} on. */
	private static Node parse(final String text, final int[] next, final int step) {
		Node node = new Node(step);
		while (next[0] < text.length() && ".0123456789".indexOf(text.charAt(next[0])) >= 0) {
			next[0]++;
		}
		if (next[0] < text.length() && text.charAt(next[0]) == '(') {
			do {
				next[0]++;
				node.following.add(parse(text, next, step + 1));
			} while (text.charAt(next[0]) == ' ');
			next[0]++;
		}
		return node;
	}

	private static final class Node {
		private final int expectedStep;
		private final List<Node> following = new ArrayList<>();
		private float y;

		private Node(final int expectedStep) {
			this.expectedStep = expectedStep;
		}

		@Override
		public String toString() {
			StringBuilder text = new StringBuilder(String.valueOf(this.y));
			for (int index = 0; index < this.following.size(); index++) {
				text.append(index == 0 ? '(' : ' ').append(this.following.get(index));
			}
			return this.following.isEmpty() ? text.toString() : text.append(')').toString();
		}
	}
}
