package com.urntt.version;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.urntt.version.feature.Category;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Checks that the links in the documents lead somewhere, and that {@code README.md} lists every feature. */
class DocumentsTest {
	private static final List<String> DOCUMENTS = Arrays.asList("README.md", "CHANGELOG.md", "AGENTS.md", "docs/behavior.md");
	private static final Pattern HEADING = Pattern.compile("#{1,6} (.+)");
	private static final Pattern LINK = Pattern.compile("\\[([^\\]]*)]\\(([^)\\s]+)\\)");
	/** What GitHub leaves out of a heading's anchor. */
	private static final Pattern NOT_IN_ANCHORS = Pattern.compile("[^\\p{L}\\p{N}_\\- ]");

	private static final String FEATURE_DETAILS = "docs/behavior.md";
	private static final Pattern FEATURE_HEADING = Pattern.compile("### (.+ \\(`([a-z0-9_]+)`.*\\))");
	private static final Pattern FEATURE_ROW = Pattern.compile("\\| \\[([^\\]]+)]\\(([^)]+)\\) \\|.*");

	@Test
	void linksLeadToFilesAndHeadings() throws IOException {
		List<String> broken = new ArrayList<>();
		for (String name : DOCUMENTS) {
			Path document = Paths.get(name);
			Matcher link = LINK.matcher(String.join("\n", read(document)));
			while (link.find()) {
				String target = link.group(2);
				if (!target.contains("://") && !leadsSomewhere(document, target)) {
					broken.add(name + ": " + link.group());
				}
			}
		}
		assertEquals(Collections.emptyList(), broken, "links that lead nowhere");
	}

	/** Each category has a table in both languages, with a row for each of its features, in the order of the settings screen. */
	@Test
	void bothLanguagesListEveryFeature() throws IOException {
		Map<String, String> details = new HashMap<>();
		for (String line : read(Paths.get(FEATURE_DETAILS))) {
			Matcher heading = FEATURE_HEADING.matcher(line);
			if (heading.matches()) {
				details.put(heading.group(2), FEATURE_DETAILS + "#" + anchor(heading.group(1)));
			}
		}
		for (String language : Arrays.asList("en_US", "zh_CN")) {
			Map<String, String> texts = TranslationsTest.load(language);
			for (Category category : Category.values()) {
				List<String> features = new ArrayList<>();
				for (Feature feature : Features.ALL) {
					if (feature.category() == category) {
						features.add(texts.get(feature.nameKey()) + " -> " + details.get(feature.id()));
					}
				}
				assertEquals(features, listed(texts.get(category.nameKey())), "features listed in " + category + " in " + language);
			}
		}
	}

	private static List<String> listed(final String category) throws IOException {
		List<String> features = new ArrayList<>();
		boolean isIn = false;
		for (String line : read(Paths.get("README.md"))) {
			if (HEADING.matcher(line).matches()) {
				isIn = line.equals("### " + category);
			}
			Matcher row = FEATURE_ROW.matcher(line);
			if (isIn && row.matches()) {
				features.add(row.group(1) + " -> " + row.group(2));
			}
		}
		return features;
	}

	private static boolean leadsSomewhere(final Path document, final String target) throws IOException {
		int hash = target.indexOf('#');
		String file = hash < 0 ? target : target.substring(0, hash);
		Path path = file.isEmpty() ? document : document.resolveSibling(file);
		return Files.exists(path) && (hash < 0 || anchors(path).contains(target.substring(hash + 1)));
	}

	private static Set<String> anchors(final Path document) throws IOException {
		Set<String> anchors = new HashSet<>();
		Map<String, Integer> uses = new HashMap<>();
		boolean isCode = false;
		for (String line : read(document)) {
			if (line.startsWith("```")) {
				isCode = !isCode;
			}
			Matcher heading = HEADING.matcher(line);
			if (!isCode && heading.matches()) {
				String anchor = anchor(heading.group(1));
				int use = uses.merge(anchor, 1, Integer::sum);
				anchors.add(use == 1 ? anchor : anchor + "-" + (use - 1));
			}
		}
		return anchors;
	}

	/** The anchor that GitHub gives a heading. */
	private static String anchor(final String heading) {
		String text = LINK.matcher(heading).replaceAll("$1").toLowerCase(Locale.ROOT);
		return NOT_IN_ANCHORS.matcher(text).replaceAll("").replace(' ', '-');
	}

	private static List<String> read(final Path document) throws IOException {
		return Files.readAllLines(document, StandardCharsets.UTF_8);
	}
}
