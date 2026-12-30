package com.urntt.version.gametest;

import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.Set;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

/** The resource pack of another mod, without any resources. Like Essential's, it comes before the game's own. */
final class OtherPack implements IResourcePack {
	@Override
	public InputStream getInputStream(final ResourceLocation location) throws IOException {
		throw new FileNotFoundException(location.toString());
	}

	@Override
	public boolean resourceExists(final ResourceLocation location) {
		return false;
	}

	@Override
	public Set<String> getResourceDomains() {
		return Collections.emptySet();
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
		return "the pack of another mod";
	}
}
