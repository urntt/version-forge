package com.urntt.version.client.assets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class GrayTexturesTest {
	private static final int[] NOTHING = {};

	@Test
	void keepsGrayLevels() throws IOException {
		check(png(8, 0, NOTHING, 0, 128, 255), 0xFF000000, 0xFF808080, 0xFFFFFFFF);
	}

	@Test
	void makesTheTransparentLevelTransparent() throws IOException {
		check(png(8, 0, new int[] {0, 128}, 0, 128, 255), 0xFF000000, 0x00808080, 0xFFFFFFFF);
		// Two bits for each pixel: 0, 1, 2.
		check(png(2, 0, new int[] {0, 1}, 0b00011000), 0xFF000000, 0x00555555, 0xFFAAAAAA);
	}

	@Test
	void keepsTransparencyOfItsOwn() throws IOException {
		check(png(8, 4, NOTHING, 0, 10, 128, 255, 200, 0), 0x0A000000, 0xFF808080, 0x00C8C8C8);
	}

	@Test
	void makesTheTransparentColorTransparent() throws IOException {
		check(png(8, 2, new int[] {0, 1, 0, 2, 0, 200}, 1, 2, 3, 1, 2, 200, 200, 2, 1), 0xFF010203, 0x000102C8, 0xFFC80201);
	}

	@Test
	void leavesOthersAlone() throws IOException {
		byte[] colored = png(8, 2, NOTHING, 1, 2, 3, 4, 5, 6, 7, 8, 9);
		assertSame(colored, GrayTextures.convert(colored));
		byte[] none = {1, 2, 3};
		assertSame(none, GrayTextures.convert(none));
	}

	private static void check(final byte[] png, final int... expected) throws IOException {
		BufferedImage picture = ImageIO.read(new ByteArrayInputStream(GrayTextures.convert(png)));
		assertArrayEquals(expected, picture.getRGB(0, 0, expected.length, 1, null, 0, expected.length));
	}

	/** A row of three pixels. */
	private static byte[] png(final int bits, final int colorType, final int[] transparent, final int... row) throws IOException {
		ByteArrayOutputStream png = new ByteArrayOutputStream();
		png.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
		chunk(png, "IHDR", bytes(0, 0, 0, 3, 0, 0, 0, 1, bits, colorType, 0, 0, 0));
		if (transparent.length > 0) {
			chunk(png, "tRNS", bytes(transparent));
		}
		ByteArrayOutputStream packed = new ByteArrayOutputStream();
		try (DeflaterOutputStream output = new DeflaterOutputStream(packed)) {
			// The row has no filter.
			output.write(0);
			output.write(bytes(row));
		}
		chunk(png, "IDAT", packed.toByteArray());
		chunk(png, "IEND", new byte[0]);
		return png.toByteArray();
	}

	private static byte[] bytes(final int... values) {
		byte[] bytes = new byte[values.length];
		for (int index = 0; index < values.length; index++) {
			bytes[index] = (byte) values[index];
		}
		return bytes;
	}

	private static void chunk(final ByteArrayOutputStream png, final String name, final byte[] data) throws IOException {
		DataOutputStream output = new DataOutputStream(png);
		output.writeInt(data.length);
		byte[] type = name.getBytes(StandardCharsets.US_ASCII);
		output.write(type);
		output.write(data);
		CRC32 checksum = new CRC32();
		checksum.update(type);
		checksum.update(data);
		output.writeInt((int) checksum.getValue());
	}
}
