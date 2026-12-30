package com.urntt.version.gametest;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureMap;

/** Finds what the game shows as a black and pink pattern. */
final class MissingTextures {
	private MissingTextures() {
	}

	/** The textures that blocks and items ask for, but that the game could not put on its atlas. */
	static List<String> onAtlas(final Minecraft client) {
		TextureMap map = client.getTextureMapBlocks();
		Map<?, ?> wanted = (Map<?, ?>) Internals.get(map, TextureMap.class, "mapRegisteredSprites");
		Map<?, ?> there = (Map<?, ?>) Internals.get(map, TextureMap.class, "mapUploadedSprites");
		return wanted.keySet().stream().filter(name -> !there.containsKey(name)).map(Object::toString).sorted().collect(Collectors.toList());
	}
}
