package com.urntt.version.command;

import com.urntt.version.feature.Features;
import java.util.Set;
import net.minecraft.entity.Entity;

/** {@link Features#DATA_COMMANDS}: the words that newer versions let commands put on an entity, saved with it as {@code Tags}. */
public final class Tags {
	public static final String KEY = "Tags";
	/** How many an entity can have. */
	private static final int LIMIT = 1024;

	private Tags() {
	}

	public static Set<String> of(final Entity entity) {
		return ((TaggedEntity) entity).version$tags();
	}

	/** Answers with whether the entity did not have it already, and has room for it. */
	public static boolean add(final Entity entity, final String tag) {
		return of(entity).size() < LIMIT && of(entity).add(tag);
	}

	/** Every entity, by a mixin. */
	public interface TaggedEntity {
		Set<String> version$tags();
	}
}
