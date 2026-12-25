package com.urntt.version.client.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.version.VersionMod;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

/**
 * Gives the game the files of the newer release that are there, over the mod's own of the same name and under those of
 * the player's resource packs. A sound event of the mod only changes to the newer sounds when all of them are there.
 */
final class NewerAssetPack implements IResourcePack {
	private static final String SOUNDS = "sounds.json";
	private static final String TEXTURE_SUFFIX = ".png";
	private static final String OWN_SOUNDS = "/assets/version/" + SOUNDS;

	private final NewerAssets assets;
	private final Map<String, NewerFile> files;

	NewerAssetPack(final NewerAssets assets) {
		this.assets = assets;
		Map<String, NewerFile> byPath = new HashMap<>();
		for (NewerFile file : assets.files().all()) {
			byPath.put(file.path(), file);
		}
		this.files = Collections.unmodifiableMap(byPath);
	}

	@Override
	public InputStream getInputStream(final ResourceLocation location) throws IOException {
		if (this.isSounds(location)) {
			return new ByteArrayInputStream(this.sounds().toString().getBytes(StandardCharsets.UTF_8));
		}
		NewerFile file = this.file(location);
		if (file == null) {
			throw new FileNotFoundException(location.toString());
		}
		return location.getResourcePath().endsWith(TEXTURE_SUFFIX)
				? new ByteArrayInputStream(GrayTextures.convert(Files.readAllBytes(this.assets.pathOf(file))))
				: Files.newInputStream(this.assets.pathOf(file));
	}

	@Override
	public boolean resourceExists(final ResourceLocation location) {
		return this.isSounds(location) || this.file(location) != null;
	}

	private boolean isSounds(final ResourceLocation location) {
		return location.getResourceDomain().equals(VersionMod.MOD_ID) && location.getResourcePath().equals(SOUNDS);
	}

	/** The file at {@code location} if it is there, or {@code null}. */
	private NewerFile file(final ResourceLocation location) {
		NewerFile file = location.getResourceDomain().equals(VersionMod.MOD_ID) ? this.files.get(location.getResourcePath()) : null;
		return file != null && this.assets.has(file) ? file : null;
	}

	/** Replaces the mod's own sounds of every event whose newer sounds are all there. */
	private JsonObject sounds() throws IOException {
		JsonObject own;
		try (Reader reader = new InputStreamReader(NewerAssetPack.class.getResourceAsStream(OWN_SOUNDS), StandardCharsets.UTF_8)) {
			own = new JsonParser().parse(reader).getAsJsonObject();
		}
		JsonObject events = new JsonObject();
		for (Map.Entry<String, JsonArray> event : this.assets.files().soundEvents().entrySet()) {
			boolean complete = true;
			for (NewerFile file : this.assets.files().filesOf(event.getKey())) {
				complete &= this.assets.has(file);
			}
			if (complete) {
				// 1.8.9 lists the volume slider of a sound here; the newer release's code chooses it.
				JsonElement category = own.getAsJsonObject(event.getKey()).get("category");
				JsonObject replaced = new JsonObject();
				replaced.addProperty("replace", true);
				replaced.add("category", category);
				replaced.add("sounds", event.getValue());
				events.add(event.getKey(), replaced);
			}
		}
		return events;
	}

	@Override
	public Set<String> getResourceDomains() {
		return Collections.singleton(VersionMod.MOD_ID);
	}

	@Override
	public <T extends IMetadataSection> T getPackMetadata(final IMetadataSerializer serializer, final String section) {
		return null;
	}

	@Override
	public BufferedImage getPackImage() {
		return null;
	}

	@Override
	public String getPackName() {
		return "version: sounds and textures of Minecraft " + this.assets.files().minecraftVersion();
	}
}
