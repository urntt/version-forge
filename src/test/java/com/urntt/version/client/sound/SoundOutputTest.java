package com.urntt.version.client.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

final class SoundOutputTest {
	private static List<String> split(final String names, final Charset charset) {
		return SoundOutput.split(ByteBuffer.wrap(names.getBytes(charset)), charset);
	}

	@Test
	void everyNameEndsWithAZero() {
		assertEquals(Collections.emptyList(), split("", StandardCharsets.UTF_8));
		assertEquals(Collections.emptyList(), split("\0", StandardCharsets.UTF_8));
		assertEquals(Collections.singletonList("Speakers"), split("Speakers\0", StandardCharsets.UTF_8));
		// LWJGL leaves the last zero out.
		assertEquals(Arrays.asList("Speakers", "Headphones (USB)"), split("Speakers\0Headphones (USB)", StandardCharsets.UTF_8));
		assertEquals(Arrays.asList("Speakers", "Headphones"), split("Speakers\0Headphones\0\0", StandardCharsets.UTF_8));
	}

	@Test
	void namesAreInTheCodePageOfTheSystem() {
		Charset chinese = Charset.forName("GBK");
		assertEquals(Arrays.asList("扬声器 (Realtek)", "耳机"), split("扬声器 (Realtek)\0耳机\0", chinese));
	}

	@Test
	void onlyWindowsNeedsAnotherDriver() {
		String usual = SoundOutput.headphoneSettings(false);
		assertTrue(usual.startsWith("[general]\n") && usual.contains("\nhrtf = true\n"), usual);
		assertFalse(usual.contains("drivers"), usual);
		// The comma lets OpenAL Soft go on with the others.
		assertEquals(usual + "drivers = dsound,\n", SoundOutput.headphoneSettings(true));
	}
}
