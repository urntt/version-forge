package com.urntt.version.client.assets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Some of the newer release's texts in the player's language: finds or downloads the file whenever they are needed and the
 * language is another one than before.
 */
final class NewerTexts {
	private static final Logger LOGGER = LogManager.getLogger();

	private final Minecraft minecraft;
	private final NewerAssets assets;
	private final BooleanSupplier isOn;
	private final Function<JsonObject, Map<String, String>> selection;
	/** The language whose texts the mod last looked for, or {@code null} for none, and how often the player had answered then. */
	private String language;
	private int answers;
	/** The texts that are being read or downloaded, or {@code null}. */
	private CompletableFuture<Map<String, String>> search;
	private Map<String, String> found = Collections.emptyMap();

	/**
	 * @param isOn whether the texts are needed
	 * @param selection picks what is needed from the texts by their newer keys
	 */
	NewerTexts(final Minecraft minecraft, final NewerAssets assets, final BooleanSupplier isOn,
			final Function<JsonObject, Map<String, String>> selection) {
		this.minecraft = minecraft;
		this.assets = assets;
		this.isOn = isOn;
		this.selection = selection;
	}

	/** Takes the texts that are there already, without waiting for a download. */
	Map<String, String> findNow() {
		this.language = this.wanted();
		NewerFile file = this.file();
		if (file != null && this.assets.find(file)) {
			this.found = this.read(file);
		}
		return this.found;
	}

	/** The language whose texts are needed, or {@code null} for none. */
	private String wanted() {
		return this.isOn.getAsBoolean() ? this.minecraft.gameSettings.language : null;
	}

	/** The newer release's file for the language, or {@code null} if it does not have that language. */
	private NewerFile file() {
		return this.language == null ? null : this.assets.files().language(this.language.toLowerCase(Locale.ROOT));
	}

	/** Looks for the texts after a change of the settings. Answers with them once they are others than before, or nothing. */
	Optional<Map<String, String>> tick() {
		String wanted = this.wanted();
		boolean canTryAgain = this.found.isEmpty() && this.answers != this.assets.answers();
		if (!Objects.equals(wanted, this.language) || canTryAgain) {
			this.language = wanted;
			this.answers = this.assets.answers();
			NewerFile file = this.file();
			this.search = file == null ? CompletableFuture.completedFuture(Collections.emptyMap())
					: this.assets.later(() -> this.assets.fetch(file) ? this.read(file) : Collections.emptyMap());
		}
		if (this.search == null || !this.search.isDone()) {
			return Optional.empty();
		}
		Map<String, String> texts = this.search.handle(NewerTexts::orNone).join();
		this.search = null;
		if (texts.equals(this.found)) {
			return Optional.empty();
		}
		this.found = texts;
		return Optional.of(texts);
	}

	private static Map<String, String> orNone(final Map<String, String> texts, final Throwable problem) {
		if (problem != null) {
			LOGGER.warn("Could not get the newer texts", problem);
			return Collections.emptyMap();
		}
		return texts;
	}

	private Map<String, String> read(final NewerFile file) {
		try (Reader reader = new InputStreamReader(this.assets.open(file), StandardCharsets.UTF_8)) {
			return Collections.unmodifiableMap(this.selection.apply(new JsonParser().parse(reader).getAsJsonObject()));
		} catch (IOException e) {
			LOGGER.warn("Could not read the newer texts", e);
			return Collections.emptyMap();
		}
	}

	/** Whether the texts are there for the language file at {@code path}. */
	boolean has(final String path) {
		return this.language != null && !this.found.isEmpty() && path.equals("lang/" + this.language + ".lang");
	}
}
