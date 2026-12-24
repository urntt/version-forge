package com.urntt.version.advancement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;

class VisibilityTest {
	/** One after another, with a second branch at the start. */
	private static final String[] CHAIN = {"root", "one", "two", "three", "four"};

	@Test
	void nothingIsSeenAtFirst() {
		assertEquals("", visible(tree("", "")));
	}

	@Test
	void twoStepsAheadAreSeen() {
		assertEquals("root one two side", visible(tree("", ""), "root"));
		assertEquals("root one two three side", visible(tree("", ""), "root", "one"));
	}

	@Test
	void whatLeadsToSomethingDoneIsSeen() {
		assertEquals("root one two three four", visible(tree("", ""), "three"));
	}

	@Test
	void aHiddenOneHidesWhatIsBehindIt() {
		assertEquals("root side", visible(tree("one", ""), "root"));
		assertEquals("root one two three side", visible(tree("one", ""), "root", "one"));
		assertEquals("root one two three four side", visible(tree("one", ""), "root", "two"));
	}

	@Test
	void oneWithoutAPictureIsNeverSeenAndHidesWhatIsBehindIt() {
		assertEquals("root side", visible(tree("", "one"), "root", "one"));
		assertEquals("root two three four side", visible(tree("", "one"), "root", "two"));
	}

	private static AdvancementTree tree(final String hidden, final String unseen) {
		Map<ResourceLocation, Advancement> all = new LinkedHashMap<>();
		for (int step = 0; step < CHAIN.length; step++) {
			add(all, CHAIN[step], step == 0 ? null : CHAIN[step - 1], hidden, unseen);
		}
		add(all, "side", "root", hidden, unseen);
		return AdvancementTree.grow(all);
	}

	private static void add(final Map<ResourceLocation, Advancement> all, final String name, final String parent, final String hidden,
			final String unseen) {
		Advancement advancement = Samples.advancement(name, parent, name.equals(unseen) ? null : Samples.display(Frame.TASK, name.equals(hidden)));
		all.put(advancement.id(), advancement);
	}

	private static String visible(final AdvancementTree tree, final String... done) {
		Progress progress = new Progress();
		for (String name : done) {
			progress.grant(tree.get(new ResourceLocation(name)), Samples.CRITERION);
		}
		return tree.all().stream().filter(Visibility.of(tree, progress)::contains).map(seen -> seen.id().getResourcePath())
				.collect(Collectors.joining(" "));
	}
}
