package com.urntt.version.client.assets;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.version.data.EntityNames;
import com.urntt.version.feature.Features;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * {@link Features#NAMES}: the newer release's names of blocks, items, mobs, effects, and enchantments in the player's
 * language. {@code names.json} says which text of the newer release is the name of what. The names go over those of 1.8.9
 * as a language file of the mod, but not over those that the player's resource packs change.
 */
public final class NewerNames {
	private static final Logger LOGGER = LogManager.getLogger();
	private static final String LIST = "/assets/version/newer_assets/names.json";
	/** What the names of things are called that have none of their own in 1.8.9, such as the two mushrooms. */
	private static final String OWN = "version.name.";
	private static final String OLDER_BANNER = "item.banner.";
	private static final String NEWER_BANNER = "block.minecraft.banner.";
	/** The colors that have other names in 1.8.9. */
	private static final Map<String, String> COLORS = new HashMap<>();

	static {
		COLORS.put("light_gray", "silver");
		COLORS.put("light_blue", "lightBlue");
	}

	private final Minecraft minecraft;
	private final NewerAssets assets;
	private final BooleanSupplier isOn;
	/** The newer release's names for the texts by the keys that they have here. */
	private final Map<String, String> newerKeys = new HashMap<>();
	/** The language whose names the mod last looked for, or {@code null} for none, and how often the player had answered then. */
	private String language;
	private int answers;
	/** The names that are being read or downloaded, or {@code null}. */
	private CompletableFuture<Map<String, String>> search;
	/** The names by the keys here, which the game's server in a single player world reads on its own thread. */
	private volatile Map<String, String> names = Collections.emptyMap();
	/** The keys that the player's resource packs have texts for. */
	private volatile Set<String> changed = Collections.emptySet();

	NewerNames(final Minecraft minecraft, final NewerAssets assets, final BooleanSupplier isOn) {
		this.minecraft = minecraft;
		this.assets = assets;
		this.isOn = isOn;
		JsonObject list = this.list();
		list.getAsJsonObject("translations").entrySet().forEach(name -> this.newerKeys.put(name.getKey(), name.getValue().getAsString()));
		for (String kind : new String[] {"items", "entities"}) {
			list.getAsJsonObject(kind).entrySet().forEach(name -> this.newerKeys.put(own(name.getKey()), name.getValue().getAsString()));
		}
	}

	private JsonObject list() {
		try (Reader reader = new InputStreamReader(NewerNames.class.getResourceAsStream(LIST), StandardCharsets.UTF_8)) {
			return new JsonParser().parse(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new IllegalStateException("The mod's jar lacks " + LIST, e);
		}
	}

	private static String own(final String name) {
		return OWN + name.replace(' ', '.');
	}

	/** Takes the names that are there already, before the game loads its languages for the first time. */
	void start() {
		this.language = this.wanted();
		NewerFile file = this.file();
		if (file != null && this.assets.find(file)) {
			this.names = this.read(file);
		}
	}

	/** The language whose names should show, or {@code null} for those of 1.8.9. */
	private String wanted() {
		return this.isOn.getAsBoolean() ? this.minecraft.gameSettings.language : null;
	}

	/** The newer release's file for the language, or {@code null} if it does not have that language. */
	private NewerFile file() {
		return this.language == null ? null : this.assets.files().language(this.language.toLowerCase(Locale.ROOT));
	}

	/** Looks for the names after a change of the settings, and shows them once they are there. */
	void tick() {
		String wanted = this.wanted();
		boolean canTryAgain = this.names.isEmpty() && this.answers != this.assets.answers();
		if (!Objects.equals(wanted, this.language) || canTryAgain) {
			this.language = wanted;
			this.answers = this.assets.answers();
			NewerFile file = this.file();
			this.search = file == null ? CompletableFuture.completedFuture(Collections.emptyMap())
					: this.assets.later(() -> this.assets.fetch(file) ? this.read(file) : Collections.emptyMap());
		}
		if (this.search != null && this.search.isDone()) {
			Map<String, String> found = this.search.handle(this::orNone).join();
			this.search = null;
			if (!found.equals(this.names)) {
				this.names = found;
				this.minecraft.getLanguageManager().onResourceManagerReload(this.minecraft.getResourceManager());
			}
		}
	}

	private Map<String, String> orNone(final Map<String, String> found, final Throwable problem) {
		if (problem != null) {
			LOGGER.warn("Could not get the newer names", problem);
			return Collections.emptyMap();
		}
		return found;
	}

	private Map<String, String> read(final NewerFile file) {
		JsonObject texts;
		try (Reader reader = new InputStreamReader(this.assets.open(file), StandardCharsets.UTF_8)) {
			texts = new JsonParser().parse(reader).getAsJsonObject();
		} catch (IOException e) {
			LOGGER.warn("Could not read the newer names", e);
			return Collections.emptyMap();
		}
		Map<String, String> found = new HashMap<>();
		for (Map.Entry<String, String> name : this.newerKeys.entrySet()) {
			if (texts.has(name.getValue())) {
				found.put(name.getKey(), texts.get(name.getValue()).getAsString());
			}
		}
		for (Map.Entry<String, JsonElement> text : texts.entrySet()) {
			if (text.getKey().startsWith(NEWER_BANNER)) {
				int color = text.getKey().lastIndexOf('.') + 1;
				String newer = text.getKey().substring(color);
				found.put(OLDER_BANNER + text.getKey().substring(NEWER_BANNER.length(), color) + COLORS.getOrDefault(newer, newer),
						text.getValue().getAsString());
			}
		}
		return Collections.unmodifiableMap(found);
	}

	/** Whether the names are there for the language file at {@code path}. */
	boolean has(final String path) {
		return this.language != null && !this.names.isEmpty() && path.equals("lang/" + this.language + ".lang");
	}

	/** The content of the language file. */
	String file(final String path) throws IOException {
		this.changed = this.changedByPacks(new ResourceLocation(path));
		StringBuilder lines = new StringBuilder();
		this.names.forEach((key, name) -> {
			if (!this.changed.contains(key)) {
				lines.append(key).append('=').append(name).append('\n');
			}
		});
		return lines.toString();
	}

	/** The keys of the texts that differ from the game's own. Forge can have a copy of those. */
	private Set<String> changedByPacks(final ResourceLocation language) throws IOException {
		Map<String, String> vanilla = new HashMap<>();
		Map<String, String> last = new HashMap<>();
		for (IResource resource : this.minecraft.getResourceManager().getAllResources(language)) {
			boolean isVanilla = resource.getResourcePackName().equals(this.minecraft.mcDefaultResourcePack.getPackName());
			try (InputStream stream = resource.getInputStream()) {
				for (String line : IOUtils.readLines(stream, StandardCharsets.UTF_8)) {
					String[] text = line.split("=", 2);
					if (text.length == 2) {
						(isVanilla ? vanilla : last).put(text[0], text[1]);
					}
				}
			}
		}
		last.entrySet().removeIf(text -> text.getValue().equals(vanilla.get(text.getKey())));
		return last.keySet();
	}

	/** The name of {@code stack} if 1.8.9 has one name for it and others, and otherwise {@code vanilla}. */
	public String of(final ItemStack stack, final String vanilla) {
		Map<String, String> current = this.names;
		if (current.isEmpty()) {
			return vanilla;
		}
		ResourceLocation id = Item.itemRegistry.getNameForObject(stack.getItem());
		if (id == null || !id.getResourceDomain().equals("minecraft") || this.changed.contains(stack.getUnlocalizedName() + ".name")) {
			return vanilla;
		}
		String key = OWN + id.getResourcePath();
		String name = current.get(key + "." + stack.getMetadata());
		return name == null ? current.getOrDefault(key, vanilla) : name;
	}

	/** The key of the name of {@code entity} if 1.8.9 has one name for it and others, and otherwise {@code vanilla}. */
	public String keyOf(final Entity entity, final String vanilla) {
		Map<String, String> current = this.names;
		if (current.isEmpty() || this.changed.contains(vanilla)) {
			return vanilla;
		}
		String key = OWN + EntityNames.of(entity);
		return current.containsKey(key) ? key : vanilla;
	}
}
