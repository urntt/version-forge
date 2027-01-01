package com.urntt.version.client.assets;

import com.google.gson.JsonArray;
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
import java.util.Collections;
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
	private final NewerNames names;

	NewerAssetPack(final NewerAssets assets, final NewerNames names) {
		this.assets = assets;
		this.names = names;
	}

	@Override
	public InputStream getInputStream(final ResourceLocation location) throws IOException {
		if (this.isSounds(location)) {
			return new ByteArrayInputStream(this.sounds().toString().getBytes(StandardCharsets.UTF_8));
		}
		if (this.isNames(location)) {
			return new ByteArrayInputStream(this.names.file(location.getResourcePath()).getBytes(StandardCharsets.UTF_8));
		}
		NewerFile file = this.file(location);
		if (file == null) {
			throw new FileNotFoundException(location.toString());
		}
		return location.getResourcePath().endsWith(TEXTURE_SUFFIX) ? new ByteArrayInputStream(this.assets.readTexture(file)) : this.assets.open(file);
	}

	@Override
	public boolean resourceExists(final ResourceLocation location) {
		return this.isSounds(location) || this.isNames(location) || this.file(location) != null;
	}

	private boolean isSounds(final ResourceLocation location) {
		return location.getResourceDomain().equals(VersionMod.MOD_ID) && location.getResourcePath().equals(SOUNDS);
	}

	private boolean isNames(final ResourceLocation location) {
		return location.getResourceDomain().equals(VersionMod.MOD_ID) && this.names.has(location.getResourcePath());
	}

	/** The file at {@code location} if it is there, or {@code null}. */
	private NewerFile file(final ResourceLocation location) {
		NewerFile file = location.getResourceDomain().equals(VersionMod.MOD_ID) ? this.assets.files().find(location.getResourcePath()) : null;
		return file != null && this.assets.has(file) ? file : null;
	}

	/** Every event whose newer sounds are all there, in place of the mod's own sounds if it has some. */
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
				JsonObject replaced = new JsonObject();
				replaced.addProperty("replace", true);
				// 1.8.9 lists the volume slider of a sound here; the newer release's code chooses it. The sounds that take the
				// place of 1.8.9's keep the slider of those.
				if (own.has(event.getKey())) {
					replaced.add("category", own.getAsJsonObject(event.getKey()).get("category"));
				}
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
