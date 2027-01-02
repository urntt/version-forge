package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class SeenRecipesPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(SeenRecipesPayload.CHANNEL.length() <= 20);
	}

	@Test
	void readsWhatItWrote() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new SeenRecipesPayload(Arrays.asList("chest", "planks@4")).write(buffer);
		assertEquals(new LinkedHashSet<>(Arrays.asList("chest", "planks@4")), SeenRecipesPayload.read(buffer).names());
		assertEquals(0, buffer.readableBytes());
	}

	@Test
	void refusesLessThanItAnnounces() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new SeenRecipesPayload(Collections.singleton("chest")).write(buffer);
		buffer.writerIndex(buffer.writerIndex() - 1);
		assertThrows(RuntimeException.class, () -> SeenRecipesPayload.read(buffer));
	}
}
