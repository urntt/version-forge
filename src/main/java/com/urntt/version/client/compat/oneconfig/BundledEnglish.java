package com.urntt.version.client.compat.oneconfig;

import com.urntt.version.VersionMod;
import java.util.Map;
import net.minecraft.util.StringTranslate;

/**
 * The mod's own English texts, which the page in OneConfig always uses: OneConfig 0.2.2 draws text with its own fonts,
 * which have no Chinese characters, and English is the mod's only other language. It also keeps the names of the page's
 * tabs, by which OneConfig's screen remembers the open one, from changing with the game's language.
 */
final class BundledEnglish {
	private static final String FILE = "/assets/" + VersionMod.MOD_ID + "/lang/en_US.lang";

	private final Map<String, String> texts = StringTranslate.parseLangFile(BundledEnglish.class.getResourceAsStream(FILE));

	/** The English text of {@code key} with {@code args} filled in. */
	String text(final String key, final Object... args) {
		return String.format(this.texts.get(key), args);
	}
}
