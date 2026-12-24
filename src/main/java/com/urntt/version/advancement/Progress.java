package com.urntt.version.advancement;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.util.ResourceLocation;

/** What a player has done for each advancement, and since when. It is saved as newer versions save it. */
final class Progress {
	private static final String CRITERIA = "criteria";
	private static final String DONE = "done";

	/** By the advancement. Those that no pack has any more stay, in case the pack comes back. */
	private final Map<ResourceLocation, Map<String, Date>> met = new HashMap<>();
	private final Set<ResourceLocation> done = new HashSet<>();

	private static SimpleDateFormat dates() {
		return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.ROOT);
	}

	/** Reads what {@link #write} wrote. Players lose nothing but what is unreadable itself. */
	static Progress read(final JsonElement json) {
		Progress progress = new Progress();
		if (!json.isJsonObject()) {
			throw new JsonParseException("Expected an object");
		}
		for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) {
			JsonElement criteria = entry.getValue().isJsonObject() ? entry.getValue().getAsJsonObject().get(CRITERIA) : null;
			if (criteria == null || !criteria.isJsonObject()) {
				continue;
			}
			Map<String, Date> met = new HashMap<>();
			for (Map.Entry<String, JsonElement> criterion : criteria.getAsJsonObject().entrySet()) {
				met.put(criterion.getKey(), date(criterion.getValue().getAsString()));
			}
			progress.met.put(new ResourceLocation(entry.getKey()), met);
		}
		return progress;
	}

	private static Date date(final String text) {
		try {
			return dates().parse(text);
		} catch (ParseException e) {
			return new Date();
		}
	}

	JsonObject write() {
		JsonObject all = new JsonObject();
		Map<String, ResourceLocation> sorted = new TreeMap<>();
		this.met.keySet().forEach(id -> sorted.put(id.toString(), id));
		sorted.forEach((name, id) -> {
			JsonObject criteria = new JsonObject();
			new TreeMap<>(this.met.get(id)).forEach((criterion, date) -> criteria.addProperty(criterion, dates().format(date)));
			JsonObject advancement = new JsonObject();
			advancement.add(CRITERIA, criteria);
			advancement.addProperty(DONE, this.done.contains(id));
			all.add(name, advancement);
		});
		return all;
	}

	/** Forgets what is not in the tree's criteria any more, and finds out what is done. */
	void follow(final AdvancementTree tree) {
		this.done.clear();
		for (Advancement advancement : tree.all()) {
			Map<String, Date> criteria = this.met.get(advancement.id());
			if (criteria != null) {
				criteria.keySet().retainAll(advancement.criteria().keySet());
				this.update(advancement);
			}
		}
	}

	private Set<String> metOf(final Advancement advancement) {
		return this.met.getOrDefault(advancement.id(), Collections.emptyMap()).keySet();
	}

	boolean isMet(final Advancement advancement, final String criterion) {
		return this.metOf(advancement).contains(criterion);
	}

	boolean isDone(final Advancement advancement) {
		return this.done.contains(advancement.id());
	}

	boolean hasAny(final Advancement advancement) {
		return !this.metOf(advancement).isEmpty();
	}

	/** How many of its requirements are met. */
	int metCount(final Advancement advancement) {
		return advancement.metCount(this.metOf(advancement)::contains);
	}

	/** Answers with whether that changed something. */
	boolean grant(final Advancement advancement, final String criterion) {
		if (this.isMet(advancement, criterion) || !advancement.criteria().containsKey(criterion)) {
			return false;
		}
		this.met.computeIfAbsent(advancement.id(), id -> new HashMap<>()).put(criterion, new Date());
		this.update(advancement);
		return true;
	}

	/** Answers with whether that changed something. */
	boolean revoke(final Advancement advancement, final String criterion) {
		if (!this.isMet(advancement, criterion)) {
			return false;
		}
		Map<String, Date> criteria = this.met.get(advancement.id());
		criteria.remove(criterion);
		if (criteria.isEmpty()) {
			this.met.remove(advancement.id());
		}
		this.update(advancement);
		return true;
	}

	private void update(final Advancement advancement) {
		if (this.metCount(advancement) == advancement.requirementCount()) {
			this.done.add(advancement.id());
		} else {
			this.done.remove(advancement.id());
		}
	}
}
