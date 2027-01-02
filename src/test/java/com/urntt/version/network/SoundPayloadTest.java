package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class SoundPayloadTest {
	@Test
	void everythingArrives() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new SoundPayload("item.bucket.fill", -12.3, 64.06, 1000.5, 0.3F, 1.4F).write(buffer);
		SoundPayload read = SoundPayload.read(buffer);
		assertEquals("item.bucket.fill", read.name());
		assertEquals(-12.375, read.x(), "the server rounds to eighths of a block");
		assertEquals(64.0, read.y());
		assertEquals(1000.5, read.z());
		assertEquals(0.3F, read.volume());
		assertEquals(1.4F, read.pitch());
		assertEquals(0, buffer.readableBytes());
	}

	@Test
	void packetsThatAreTooShortAreRefused() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		buffer.writeString("item.bucket.fill");
		buffer.writeInt(0);
		assertThrows(RuntimeException.class, () -> SoundPayload.read(buffer));
	}

	@Test
	void theChannelFits() {
		assertTrue(SoundPayload.CHANNEL.length() <= 20);
	}
}
