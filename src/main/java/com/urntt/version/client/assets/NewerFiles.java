package com.urntt.version.client.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Which sounds and textures of the newer Minecraft release the features use. The mod does not contain them, because
 * they are Mojang's. {@code features.json} names them by feature, and {@code files.json}, which the Gradle task {@code
 * updateNewerAssets} writes from it, says what they have to be and where they are.
 */
public final class NewerFiles {
	private static final String FOLDER = "/assets/version/newer_assets/";
	private static final String SOUNDS = "sounds";
	private static final String TEXTURES = "textures";
	/** The textures of 1.8.9 that a feature shows as the newer release has them, with their newer names. */
	private static final String REPLACES = "replaces";

	private final JsonObject source;
	private final Map<String, NewerFile> files = new LinkedHashMap<>();
	private final Map<String, Set<NewerFile>> filesByUser = new HashMap<>();
	private final Map<String, String> replacements = new TreeMap<>();
	private final Map<String, String> usersOfReplacements = new HashMap<>();

	NewerFiles(final JsonObject features, final JsonObject source) {
		this.source = source;
		for (Map.Entry<String, JsonElement> entry : source.getAsJsonObject("files").entrySet()) {
			JsonObject file = entry.getValue().getAsJsonObject();
			this.files.put(entry.getKey(), new NewerFile(entry.getKey(), file.get("sha1").getAsString(), file.get("size").getAsInt(),
					file.has("offset") ? file.get("offset").getAsInt() : 0, file.has("compressed") ? file.get("compressed").getAsInt() : 0));
		}
		for (Map.Entry<String, JsonElement> feature : features.entrySet()) {
			JsonObject names = feature.getValue().getAsJsonObject();
			if (names.has(REPLACES)) {
				names.getAsJsonObject(REPLACES).entrySet().forEach(old -> {
					this.replacements.put(old.getKey(), old.getValue().getAsString());
					this.usersOfReplacements.put(old.getKey(), feature.getKey());
				});
			}
			this.filesByUser.put(feature.getKey(), this.filesOf(names));
		}
	}

	/** Reads the lists in the mod's jar. */
	public static NewerFiles load() {
		return new NewerFiles(read("features.json"), read("files.json"));
	}

	private static JsonObject read(final String name) {
		try (InputStream stream = NewerFiles.class.getResourceAsStream(FOLDER + name);
				Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
			return new JsonParser().parse(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("The mod's jar lacks " + name, e);
		}
	}

	/** The release the files are taken from, for example 26.4.1. */
	public String minecraftVersion() {
		return this.source.get("minecraft").getAsString();
	}

	/** Where Mojang's server has the release's jar. */
	String clientUrl() {
		return this.source.get("client").getAsString();
	}

	/** Where Mojang's server has the objects of the asset index. */
	String objectsUrl() {
		return this.source.get("objects").getAsString();
	}

	public Collection<NewerFile> all() {
		return Collections.unmodifiableCollection(this.files.values());
	}

	/** The ids of the features and options that use files. */
	public Set<String> users() {
		return Collections.unmodifiableSet(this.filesByUser.keySet());
	}

	/** The files that the feature or the option with the id {@code user} uses; none for most. */
	public Set<NewerFile> neededBy(final String user) {
		Set<NewerFile> needed = this.filesByUser.get(user);
		return needed == null ? Collections.<NewerFile>emptySet() : needed;
	}

	/** The files of the sounds and textures that {@code names} lists. */
	private Set<NewerFile> filesOf(final JsonObject names) {
		Set<NewerFile> needed = new LinkedHashSet<>();
		if (names.has(SOUNDS)) {
			for (JsonElement event : names.getAsJsonArray(SOUNDS)) {
				needed.addAll(this.filesOf(event.getAsString()));
			}
		}
		if (names.has(TEXTURES)) {
			for (JsonElement texture : names.getAsJsonArray(TEXTURES)) {
				needed.add(this.texture(texture.getAsString()));
			}
		}
		if (names.has(REPLACES)) {
			for (Map.Entry<String, JsonElement> old : names.getAsJsonObject(REPLACES).entrySet()) {
				needed.add(this.texture(old.getValue().getAsString()));
			}
		}
		return Collections.unmodifiableSet(needed);
	}

	/** The newer release's texture with this name, or {@code null} if no feature uses it. */
	NewerFile texture(final String name) {
		return this.files.get(TEXTURES + "/" + name + ".png");
	}

	/** The newer names of the textures that take the place of 1.8.9's as they are, by the names in 1.8.9. */
	Map<String, String> replacements() {
		return Collections.unmodifiableMap(this.replacements);
	}

	/** The id of the feature that shows one of the {@link #replacements()} instead of 1.8.9's texture {@code name}. */
	String userOfReplacement(final String name) {
		return this.usersOfReplacements.get(name);
	}

	/** The names of the sound events with the newer release's choice of sounds, as its {@code sounds.json} lists them. */
	Map<String, JsonArray> soundEvents() {
		Map<String, JsonArray> events = new LinkedHashMap<>();
		for (Map.Entry<String, JsonElement> entry : this.source.getAsJsonObject(SOUNDS).entrySet()) {
			events.put(entry.getKey(), entry.getValue().getAsJsonArray());
		}
		return events;
	}

	/** The files that {@code event} chooses from. */
	Set<NewerFile> filesOf(final String event) {
		Set<NewerFile> sounds = new LinkedHashSet<>();
		for (JsonElement sound : this.source.getAsJsonObject(SOUNDS).getAsJsonArray(event)) {
			String name = sound.isJsonObject() ? sound.getAsJsonObject().get("name").getAsString() : sound.getAsString();
			sounds.add(this.files.get(SOUNDS + "/" + name + ".ogg"));
		}
		return sounds;
	}
}
