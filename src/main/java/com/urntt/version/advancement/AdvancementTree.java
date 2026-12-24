package com.urntt.version.advancement;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.urntt.version.VersionMod;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** All advancements of a server, and what they are waiting for. */
public final class AdvancementTree {
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);

	private final Map<ResourceLocation, Advancement> all = new LinkedHashMap<>();
	private final List<Advancement> roots = new ArrayList<>();
	private final Map<Trigger<?>, List<Watch<?>>> watches = new HashMap<>();

	/** Reads advancements, without those that are wrong and those behind them. Those of {@code packs} replace others. */
	static AdvancementTree of(final Map<ResourceLocation, JsonElement> builtIn, final Map<ResourceLocation, String> packs) {
		Map<ResourceLocation, JsonElement> all = new LinkedHashMap<>(builtIn);
		packs.forEach((id, text) -> {
			try {
				all.put(id, new JsonParser().parse(text));
			} catch (JsonParseException e) {
				LOGGER.error("The advancement {} is malformed: {}", id, e.getMessage());
			}
		});
		return of(all);
	}

	static AdvancementTree of(final Map<ResourceLocation, JsonElement> all) {
		Map<ResourceLocation, Advancement> waiting = new LinkedHashMap<>();
		all.forEach((id, json) -> {
			try {
				waiting.put(id, Advancement.parse(id, json));
			} catch (JsonParseException | IllegalStateException | ClassCastException | NumberFormatException | UnsupportedOperationException e) {
				LOGGER.error("The advancement {} does not work here: {}", id, e.getMessage());
			}
		});
		return grow(waiting);
	}

	/** Puts advancements together, without those whose parent is missing. */
	static AdvancementTree grow(final Map<ResourceLocation, Advancement> waiting) {
		AdvancementTree tree = new AdvancementTree();
		int before;
		do {
			before = waiting.size();
			for (Iterator<Advancement> left = waiting.values().iterator(); left.hasNext();) {
				if (tree.add(left.next())) {
					left.remove();
				}
			}
		} while (waiting.size() < before);
		waiting.values().forEach(lost -> LOGGER.error("The advancement {} is behind {}, which is not there", lost.id(), lost.parentId()));
		tree.roots.stream().filter(root -> root.display() != null)
				.forEach(root -> TreeLayout.arrange(root, Advancement::shownBehind, Advancement::setPlace));
		return tree;
	}

	private boolean add(final Advancement advancement) {
		Advancement parent = this.all.get(advancement.parentId());
		if (advancement.parentId() == null) {
			this.roots.add(advancement);
		} else if (parent != null) {
			advancement.setParent(parent);
		} else {
			return false;
		}
		this.all.put(advancement.id(), advancement);
		advancement.criteria().forEach((name, criterion) -> this.watch(advancement, name, criterion));
		return true;
	}

	private <T> void watch(final Advancement advancement, final String name, final Criterion<T> criterion) {
		this.watches.computeIfAbsent(criterion.trigger, trigger -> new ArrayList<>()).add(new Watch<>(advancement, name, criterion));
	}

	/** What waits for a trigger. */
	@SuppressWarnings("unchecked")
	<T> List<Watch<T>> watching(final Trigger<T> trigger) {
		return (List<Watch<T>>) (List<?>) this.watches.getOrDefault(trigger, Collections.emptyList());
	}

	/** Null if there is none. */
	public Advancement get(final ResourceLocation id) {
		return this.all.get(id);
	}

	public Collection<Advancement> all() {
		return Collections.unmodifiableCollection(this.all.values());
	}

	List<Advancement> roots() {
		return this.roots;
	}

	/** A criterion of an advancement. */
	static final class Watch<T> {
		final Advancement advancement;
		final String name;
		final Criterion<T> criterion;

		Watch(final Advancement advancement, final String name, final Criterion<T> criterion) {
			this.advancement = advancement;
			this.name = name;
			this.criterion = criterion;
		}
	}
}
