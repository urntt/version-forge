package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class CloudPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(CloudPayload.CHANNEL.length() <= 20);
		assertTrue(PotionPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new CloudPayload(5, 1.5, 2.25, -3.125, 2.5F, -0.005F, 0x112233, true).write(buffer);
		assertEquals(1 + 3 * 8 + 2 * 4 + 4 + 1, buffer.readableBytes());
		CloudPayload read = CloudPayload.read(buffer);
		assertEquals(5, read.id());
		assertEquals(1.5, read.x());
		assertEquals(2.25, read.y());
		assertEquals(-3.125, read.z());
		assertEquals(2.5F, read.radius());
		assertEquals(-0.005F, read.radiusPerTick());
		assertEquals(0x112233, read.color());
		assertTrue(read.isWaiting());
		assertEquals(0, buffer.readableBytes());
		assertThrows(RuntimeException.class, () -> CloudPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
	}

	/** The items of the game do not exist in unit tests, so only an ordinary one can be written. */
	@Test
	void anOrdinaryArrowHasNoPotion() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new PotionPayload(300, null).write(buffer);
		PotionPayload read = PotionPayload.read(buffer);
		assertEquals(300, read.entityId());
		assertNull(read.potion());
		assertEquals(0, buffer.readableBytes());
		assertThrows(RuntimeException.class, () -> PotionPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
	}
}
