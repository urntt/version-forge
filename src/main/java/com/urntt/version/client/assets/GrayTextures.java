package com.urntt.version.client.assets;

import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;

/**
 * Turns pictures into ones that Java 8 reads as the newer game does. It takes gray levels for linear ones, which makes
 * them lighter, and ignores the color that stands for transparency in pictures without a palette.
 */
final class GrayTextures {
	private static final int SIGNATURE_LENGTH = 8;
	/** Where the header, which comes first, has the kind of colors. */
	private static final int COLOR_TYPE = 25;
	private static final int GRAY = 0;
	private static final int RGB = 2;
	private static final int GRAY_WITH_ALPHA = 4;
	/** Length and name of a chunk before what it holds, and its checksum behind that. */
	private static final int CHUNK_START = 8;
	private static final int CHUNK_END = 4;
	private static final int TRANSPARENCY = 0x74524E53;
	private static final int OPAQUE = 0xFF000000;
	private static final int FULL_BYTE = 8;

	private GrayTextures() {
	}

	/** The {@code png} in colors that need no conversion, or itself if it has such. */
	static byte[] convert(final byte[] png) throws IOException {
		int type = png.length > COLOR_TYPE ? png[COLOR_TYPE] : -1;
		int transparent = type == GRAY || type == RGB ? transparent(png, type) : -1;
		if (type != GRAY && type != GRAY_WITH_ALPHA && transparent == -1) {
			return png;
		}
		BufferedImage picture = ImageIO.read(new ByteArrayInputStream(png));
		Raster stored = picture.getRaster();
		BufferedImage converted = new BufferedImage(picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < picture.getHeight(); y++) {
			for (int x = 0; x < picture.getWidth(); x++) {
				int color = type != RGB && stored.getSampleModel().getSampleSize(0) == FULL_BYTE ? stored.getSample(x, y, 0) * 0x010101
						: picture.getRGB(x, y) & ~OPAQUE;
				int alpha = stored.getNumBands() == 2 ? stored.getSample(x, y, 1) << 24 : color == transparent ? 0 : OPAQUE;
				converted.setRGB(x, y, alpha | color);
			}
		}
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		ImageIO.write(converted, "png", output);
		return output.toByteArray();
	}

	/** The color that stands for transparency, or -1. */
	private static int transparent(final byte[] png, final int type) {
		ByteBuffer chunks = ByteBuffer.wrap(png);
		int start = SIGNATURE_LENGTH;
		while (start + CHUNK_START <= png.length) {
			int data = start + CHUNK_START;
			if (chunks.getInt(start + 4) == TRANSPARENCY) {
				// Two bytes for each level, whatever the picture itself has.
				if (type == RGB) {
					return chunks.getShort(data) << 16 | chunks.getShort(data + 2) << 8 | chunks.getShort(data + 4);
				}
				int levels = (1 << png[COLOR_TYPE - 1]) - 1;
				return chunks.getShort(data) * 0xFF / levels * 0x010101;
			}
			start = data + chunks.getInt(start) + CHUNK_END;
		}
		return -1;
	}
}
