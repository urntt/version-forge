package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class HandsPayloadTest {
	private static final int NOTHING = -1;

	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(HandsPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		HandsPayload hands = HandsPayload.read(buffer(5, 3));
		assertEquals(5, hands.entityId());
		assertFalse(hands.isUsual());
		PacketBuffer written = new PacketBuffer(Unpooled.buffer());
		hands.write(written);
		assertEquals(buffer(5, 3), written);
		assertTrue(HandsPayload.read(buffer(5, 0)).isUsual());
	}

	@Test
	void whatIsMissingIsAnError() {
		assertThrows(RuntimeException.class, () -> HandsPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
		assertThrows(RuntimeException.class, () -> HandsPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1).writeByte(0))));
	}

	/** The hands of a player with nothing in the offhand. */
	private static PacketBuffer buffer(final int entityId, final int flags) {
		return new PacketBuffer(Unpooled.buffer().writeByte(entityId).writeByte(flags).writeShort(NOTHING));
	}
}
