package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class ArmsPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(ArmsPayload.CHANNEL.length() <= 20);
	}

	/** The test of urntt/version, which writes them, has the same bytes. */
	@Test
	void theBytesAreRead() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer().writeByte(0xAC).writeByte(2).writeByte(5));
		assertEquals(300, ArmsPayload.read(buffer).entityId());
		assertEquals(0, buffer.readableBytes());
		assertThrows(RuntimeException.class, () -> ArmsPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
	}

	@Test
	void everyPlayerHasAnotherNumberForTheOffhand() {
		assertEquals(0, ArmsPayload.holder(-1));
		assertEquals(300, ArmsPayload.holder(-301));
	}
}
