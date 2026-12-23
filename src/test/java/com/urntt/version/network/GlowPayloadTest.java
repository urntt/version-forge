package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class GlowPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(GlowPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new GlowPayload(5, 0xFF5511).write(buffer);
		assertEquals(5, buffer.getByte(0));
		assertEquals(0xFF5511, buffer.getInt(1));
		GlowPayload read = GlowPayload.read(buffer);
		assertEquals(5, read.entityId());
		assertEquals(0xFF5511, read.color());
		assertEquals(0, buffer.readableBytes());
		assertThrows(RuntimeException.class, () -> GlowPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
	}
}
