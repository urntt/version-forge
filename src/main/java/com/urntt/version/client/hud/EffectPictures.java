package com.urntt.version.client.hud;

import com.urntt.version.effect.NewerEffect;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;

/** The pictures of status effects that 1.8.9 lacks. Other mods add theirs. */
public final class EffectPictures {
	private static final Map<Potion, ResourceLocation> OF_OTHER_MODS = new IdentityHashMap<>();

	private EffectPictures() {
	}

	/**
	 * Called by other mods while the game starts: {@code icon}, a texture 18 pixels wide, is shown wherever the game shows the
	 * picture of {@code potion}.
	 */
	public static void add(final Potion potion, final ResourceLocation icon) {
		OF_OTHER_MODS.put(potion, icon);
	}

	/** The texture with the picture of {@code potion}, or {@code null} if it is not a file of its own. */
	public static ResourceLocation of(final Potion potion) {
		return potion instanceof NewerEffect ? ((NewerEffect) potion).icon() : OF_OTHER_MODS.get(potion);
	}
}
