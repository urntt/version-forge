package com.urntt.version.client.assets;

import com.urntt.version.client.assets.RebuiltTextures.Rebuilt;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

/**
 * Gives the game the newer release's textures of the blocks and items it already has, over its own and those of the mods
 * and under those of the player's resource packs. Textures that did not change, or whose files are not there, stay.
 */
final class NewerTexturePack implements IResourcePack {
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
	private boolean active;

	NewerTexturePack(final NewerAssets assets, final IResourcePack vanilla) {
		this.assets = assets;
		this.vanilla = vanilla;
	}

	/** Whether the game got the newer textures when it last loaded its resources. */
	boolean isActive() {
		return this.active;
	}

	/** Must only change right before the game loads its resources again. */
	void setActive(final boolean active) {
		this.active = active;
	}

	/** Whether there is any texture to show. */
	boolean hasAny() {
		return this.assets.files().replacements().keySet().stream().anyMatch(this::has);
	}

	@Override
	public boolean resourceExists(final ResourceLocation location) {
		if (!this.active || !location.getResourceDomain().equals(DOMAIN)) {
			return false;
		}
		String animated = name(location, ANIMATION_SUFFIX);
		if (animated != null) {
			return this.has(animated) && (animated.equals(COMMAND_BLOCK) || this.vanilla.resourceExists(location));
		}
		String name = name(location, SUFFIX);
		return name != null && this.has(name);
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
		return new ByteArrayInputStream(rebuilt == null ? this.read(this.assets.files().replacements().get(name)) : this.paint(rebuilt));
	}

	/** The name of the texture that {@code location} is about, or {@code null}. */
	private static String name(final ResourceLocation location, final String suffix) {
		String path = location.getResourcePath();
		return path.startsWith(PREFIX) && path.endsWith(suffix) ? path.substring(PREFIX.length(), path.length() - suffix.length()) : null;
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
		return GrayTextures.convert(Files.readAllBytes(this.assets.pathOf(this.assets.files().texture(newer))));
	}

	private byte[] paint(final Rebuilt rebuilt) throws IOException {
		List<BufferedImage> sources = new ArrayList<>();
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
		return "version: blocks and items of Minecraft " + this.assets.files().minecraftVersion();
	}
}
