package com.urntt.version.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.UnaryOperator;

/**
 * The fields of an object in a data pack. Whoever reads them says when they are done, and what is left then is something
 * that the mod does not know, which is better told than ignored.
 */
public final class Fields {
	private static final String NAMESPACE = "minecraft:";

	private final Map<String, JsonElement> all = new LinkedHashMap<>();
	private final Set<String> unread = new TreeSet<>();

	private Fields(final JsonElement json, final UnaryOperator<String> naming) {
		if (json == null || !json.isJsonObject()) {
			throw new JsonParseException("Expected an object, not " + json);
		}
		for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) {
			this.all.put(naming.apply(entry.getKey()), entry.getValue());
		}
		this.unread.addAll(this.all.keySet());
	}

	/** @throws JsonParseException if {@code json} is no object */
	public static Fields of(final JsonElement json) {
		return new Fields(json, Fields::plain);
	}

	/** The same, for names that the pack makes up. */
	public static Fields raw(final JsonElement json) {
		return new Fields(json, UnaryOperator.identity());
	}

	/** Takes the game's own namespace off a name. */
	public static String plain(final String name) {
		return name.startsWith(NAMESPACE) ? name.substring(NAMESPACE.length()) : name;
	}

	/** The names of all fields, as they are written. */
	public Set<String> names() {
		return Collections.unmodifiableSet(this.all.keySet());
	}

	public boolean has(final String name) {
		return this.all.containsKey(name);
	}

	/** The field, or null. */
	public JsonElement take(final String name) {
		this.unread.remove(name);
		return this.all.get(name);
	}

	public JsonElement need(final String name) {
		JsonElement value = this.take(name);
		if (value == null) {
			throw new JsonParseException("Missing " + name);
		}
		return value;
	}

	public String text(final String name, final String other) {
		JsonElement value = this.take(name);
		return value == null ? other : primitive(value).getAsString();
	}

	public int number(final String name, final int other) {
		JsonElement value = this.take(name);
		return value == null ? other : primitive(value).getAsInt();
	}

	public boolean flag(final String name, final boolean other) {
		JsonElement value = this.take(name);
		return value == null ? other : primitive(value).getAsBoolean();
	}

	/** Newer versions let a list of one thing be that thing. Empty if the field is missing. */
	public List<JsonElement> list(final String name) {
		return list(this.take(name));
	}

	public static List<JsonElement> list(final JsonElement value) {
		if (value == null) {
			return Collections.emptyList();
		}
		if (!value.isJsonArray()) {
			return Collections.singletonList(value);
		}
		List<JsonElement> list = new ArrayList<>();
		((JsonArray) value).forEach(list::add);
		return list;
	}

	/** One name or several, without the game's own namespace. */
	public static List<String> names(final JsonElement value) {
		List<String> names = new ArrayList<>();
		for (JsonElement name : list(value)) {
			names.add(plain(primitive(name).getAsString()));
		}
		return names;
	}

	private static JsonElement primitive(final JsonElement value) {
		if (!value.isJsonPrimitive()) {
			throw new JsonParseException("Expected a plain value, not " + value);
		}
		return value;
	}

	/** @throws JsonParseException if there are fields that nobody took */
	public void end() {
		if (!this.unread.isEmpty()) {
			throw new JsonParseException("1.8.9 has no " + String.join(", ", this.unread));
		}
	}
}
