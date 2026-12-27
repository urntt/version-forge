package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class EffectsPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(EffectsPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new EffectsPayload(5, new int[] {1, 200}).write(buffer);
		assertEquals(buffer(5, 2, 1, 200), buffer);
		EffectsPayload read = EffectsPayload.read(buffer);
		assertEquals(5, read.entityId());
		assertArrayEquals(new int[] {1, 200}, read.effects());
		assertEquals(0, buffer.readableBytes());
		assertEquals(0, EffectsPayload.read(buffer(5, 0)).effects().length);
	}

	@Test
	void whatIsMalformedIsAnError() {
		assertThrows(RuntimeException.class, () -> EffectsPayload.read(buffer(5)));
		assertThrows(RuntimeException.class, () -> EffectsPayload.read(buffer(5, 2, 1)));
		assertThrows(RuntimeException.class, () -> EffectsPayload.read(buffer(5, 257)));
		assertThrows(RuntimeException.class, () -> EffectsPayload.read(buffer(5, -1)));
	}

	private static PacketBuffer buffer(final int... numbers) {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		for (int number : numbers) {
			buffer.writeVarIntToBuffer(number);
		}
		return buffer;
	}
}
