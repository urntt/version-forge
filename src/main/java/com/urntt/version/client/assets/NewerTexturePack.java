package com.urntt.version.client.assets;

import com.urntt.version.client.assets.RebuiltTextures.Rebuilt;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

/**
 * Gives the game the newer release's textures of what it already has, over its own and those of the mods and under those
 * of the player's resource packs. Textures that did not change, or whose files are not there, stay.
 */
final class NewerTexturePack implements IResourcePack {
	static final List<Feature> FEATURES = Collections.unmodifiableList(
			Arrays.asList(Features.BLOCK_ITEM_TEXTURES, Features.MOB_TEXTURES, Features.SCREEN_TEXTURES));
	private static final String DOMAIN = "minecraft";
	private static final String PREFIX = "textures/";
	private static final String SUFFIX = ".png";
	private static final String ANIMATION_SUFFIX = SUFFIX + ".mcmeta";
	/** The only texture that moves since then. */
	private static final String COMMAND_BLOCK = "blocks/command_block";
	private static final String COMMAND_BLOCK_ANIMATION = "{\"animation\": {\"frametime\": 10, \"interpolate\": true}}";

	private final NewerAssets assets;
	/** The game's own resources. */
	private final IResourcePack vanilla;
	/** The features whose textures the game got when it last loaded its resources. */
	private Set<Feature> shown = Collections.emptySet();
	/** The features for which there are files, and how many files there were then. */
	private Set<Feature> available = Collections.emptySet();
	private int lookedAt = -1;

	NewerTexturePack(final NewerAssets assets, final IResourcePack vanilla) {
		this.assets = assets;
		this.vanilla = vanilla;
	}

	Set<Feature> shown() {
		return this.shown;
	}

	/** Must only change right before the game loads its resources again. */
	void show(final Set<Feature> features) {
		this.shown = features;
	}

	/** The features that could show any texture. This is asked in each tick, but only looks again when there are more files. */
	Set<Feature> available() {
		int count = this.assets.count();
		if (count != this.lookedAt) {
			this.lookedAt = count;
			Set<String> ids = Stream.concat(this.assets.files().replacements().keySet().stream(), RebuiltTextures.all().keySet().stream())
					.filter(this::has).map(this::featureId).collect(Collectors.toSet());
			this.available = FEATURES.stream().filter(feature -> ids.contains(feature.id())).collect(Collectors.toSet());
		}
		return this.available;
	}

	@Override
	public boolean resourceExists(final ResourceLocation location) {
		if (this.shown.isEmpty() || !location.getResourceDomain().equals(DOMAIN)) {
			return false;
		}
		String animated = name(location, ANIMATION_SUFFIX);
		if (animated != null) {
			return this.shows(animated) && (animated.equals(COMMAND_BLOCK) || this.vanilla.resourceExists(location));
		}
		String name = name(location, SUFFIX);
		return name != null && this.shows(name);
	}

	@Override
	public InputStream getInputStream(final ResourceLocation location) throws IOException {
		if (!this.resourceExists(location)) {
			throw new FileNotFoundException(location.toString());
		}
		String animated = name(location, ANIMATION_SUFFIX);
		if (animated != null) {
			// Apart from the command block, what moves still moves as in 1.8.9.
			return animated.equals(COMMAND_BLOCK) ? new ByteArrayInputStream(COMMAND_BLOCK_ANIMATION.getBytes(StandardCharsets.UTF_8))
					: this.vanilla.getInputStream(location);
		}
		String name = name(location, SUFFIX);
		Rebuilt rebuilt = RebuiltTextures.all().get(name);
		return new ByteArrayInputStream(rebuilt == null ? this.read(this.assets.files().replacements().get(name))
				: this.paint(rebuilt, location));
	}

	/** The name of the texture that {@code location} is about, or {@code null}. */
	private static String name(final ResourceLocation location, final String suffix) {
		String path = location.getResourcePath();
		return path.startsWith(PREFIX) && path.endsWith(suffix) ? path.substring(PREFIX.length(), path.length() - suffix.length()) : null;
	}

	private boolean shows(final String name) {
		String feature = this.featureId(name);
		return feature != null && this.shown.stream().anyMatch(shown -> shown.id().equals(feature)) && this.has(name);
	}

	/** The feature that has a newer texture for {@code name}, or {@code null}. */
	private String featureId(final String name) {
		Rebuilt rebuilt = RebuiltTextures.all().get(name);
		return rebuilt == null ? this.assets.files().userOfReplacement(name) : rebuilt.feature().id();
	}

	private boolean has(final String name) {
		Rebuilt rebuilt = RebuiltTextures.all().get(name);
		if (rebuilt == null) {
			String newer = this.assets.files().replacements().get(name);
			return newer != null && this.isThere(newer);
		}
		return rebuilt.sources().stream().allMatch(this::isThere);
	}

	private boolean isThere(final String newer) {
		NewerFile file = this.assets.files().texture(newer);
		return file != null && this.assets.has(file);
	}

	private byte[] read(final String newer) throws IOException {
		return this.assets.readTexture(this.assets.files().texture(newer));
	}

	private byte[] paint(final Rebuilt rebuilt, final ResourceLocation location) throws IOException {
		List<BufferedImage> sources = new ArrayList<>();
		if (rebuilt.isOverOlder()) {
			try (InputStream older = this.vanilla.getInputStream(location)) {
				sources.add(ImageIO.read(older));
			}
		}
		for (String source : rebuilt.sources()) {
			sources.add(ImageIO.read(new ByteArrayInputStream(this.read(source))));
		}
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(rebuilt.paint(sources), "png", output);
		return output.toByteArray();
	}

	@Override
	public Set<String> getResourceDomains() {
		return Collections.singleton(DOMAIN);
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
		return "version: textures of Minecraft " + this.assets.files().minecraftVersion();
	}
}
