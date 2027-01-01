package com.urntt.version.client.assets;

import com.google.gson.JsonObject;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;

/**
 * What the background music is called. The names with their composers are texts of the newer release, which the mod takes from
 * the player's own copy or downloads; without them, it is what the file is called there.
 */
public final class SongNames {
	private static final String PREFIX = "music.";
	private static final String FOLDER = "sounds/";
	private static final String SUFFIX = ".ogg";
	/** The newer names of 1.8.9's songs, which have the same recordings: their lengths are equal to a tenth of a second. */
	private static final Map<String, String> OLDER = new HashMap<>();

	static {
		older("music.game.", "calm1 minecraft", "calm2 clark", "calm3 sweden", "hal1 subwoofer_lullaby", "hal2 living_mice", "hal3 haggstrom",
				"hal4 danny", "nuance1 key", "nuance2 oxygene", "piano1 dry_hands", "piano2 wet_hands", "piano3 mice_on_venus");
		older("music.game.creative.", "creative1 biome_fest", "creative2 blind_spots", "creative3 haunt_muskie", "creative4 aria_math",
				"creative5 dreiton", "creative6 taswell");
		older("music.game.nether.", "nether1 concrete_halls", "nether2 dead_voxel", "nether3 warmth", "nether4 ballad_of_the_cats");
		older("music.game.end.", "credits alpha", "end the_end");
		older("music.menu.", "menu1 mutation", "menu2 moog_city_2", "menu3 beginning_2", "menu4 floating_trees");
	}

	private final NewerTexts texts;
	private Map<String, String> names;

	SongNames(final Minecraft minecraft, final NewerAssets assets, final BooleanSupplier isOn) {
		this.texts = new NewerTexts(minecraft, assets, isOn, SongNames::select);
		this.names = Collections.emptyMap();
	}

	private static void older(final String prefix, final String... names) {
		for (String name : names) {
			String[] words = name.split(" ");
			OLDER.put(prefix + words[0], prefix + words[1]);
		}
	}

	private static Map<String, String> select(final JsonObject texts) {
		return texts.entrySet().stream().filter(text -> text.getKey().startsWith(PREFIX))
				.collect(Collectors.toMap(Map.Entry::getKey, text -> text.getValue().getAsString()));
	}

	void tick() {
		this.texts.tick().ifPresent(found -> this.names = found);
	}

	/** The name of the song in the file at {@code path}, for example {@code sounds/music/game/calm3.ogg}. */
	public String of(final String path) {
		String key = key(path);
		return this.names.getOrDefault(key, words(key.substring(key.lastIndexOf('.') + 1)));
	}

	/** The newer release's translation key for the song in the file at {@code path}. */
	static String key(final String path) {
		String file = path.startsWith(FOLDER) ? path.substring(FOLDER.length()) : path;
		String key = (file.endsWith(SUFFIX) ? file.substring(0, file.length() - SUFFIX.length()) : file).replace('/', '.');
		return OLDER.getOrDefault(key, key);
	}

	/** Makes "Aria Math" of {@code aria_math}. */
	private static String words(final String name) {
		return Arrays.stream(name.split("_")).filter(word -> !word.isEmpty()).map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
				.collect(Collectors.joining(" "));
	}
}
