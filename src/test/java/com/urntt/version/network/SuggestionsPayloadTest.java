package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

/** Checks the payload's format, which urntt/version shares. */
class SuggestionsPayloadTest {
	/** The longest channel name 1.8.9 can read, see {@code S3FPacketCustomPayload}. */
	private static final int MAX_CHANNEL_LENGTH = 20;

	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(SuggestionsPayload.CHANNEL.length() <= MAX_CHANNEL_LENGTH);
	}

	@Test
	void versionsReadBackInOrder() {
		Map<String, String> versions = new LinkedHashMap<>();
		versions.put("velocity_cutoff", "26.4.1");
		versions.put("mining_fatigue", "1.7.10");
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		SuggestionsPayload.write(buffer, versions);
		assertEquals(versions, SuggestionsPayload.read(buffer));
		assertEquals(0, buffer.readableBytes(), "nothing should be left over");
	}

	/** The bytes are spelled out, because the other mod writes and reads them with its own code. */
	@Test
	void theFormatIsACountAndThenPairsOfStrings() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		SuggestionsPayload.write(buffer, Collections.singletonMap("ab", "1.8.9"));
		byte[] written = new byte[buffer.readableBytes()];
		buffer.readBytes(written);
		assertArrayEquals("\u0001\u0002ab\u00051.8.9".getBytes(StandardCharsets.UTF_8), written);
	}

	@Test
	void theNewestReleaseIsCalledCurrentByTheOtherMod() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		SuggestionsPayload.write(buffer, Collections.singletonMap("velocity_cutoff", "current"));
		assertEquals(Collections.singletonMap("velocity_cutoff", "26.4.1"), SuggestionsPayload.read(buffer));
	}

	@Test
	void aTruncatedPayloadIsRefused() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		buffer.writeVarIntToBuffer(2);
		buffer.writeString("velocity_cutoff");
		assertThrows(RuntimeException.class, () -> SuggestionsPayload.read(buffer));
	}
}
