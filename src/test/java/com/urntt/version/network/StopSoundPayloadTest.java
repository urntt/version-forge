package com.urntt.version.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

class StopSoundPayloadTest {
	@Test
	void theChannelFitsIntoThePacket() {
		assertTrue(StopSoundPayload.CHANNEL.length() <= 20);
	}

	@Test
	void theFormatIsKept() {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		new StopSoundPayload("record", "minecraft:records.cat").write(buffer);
		assertEquals(1 + 6 + 1 + 21, buffer.readableBytes());
		StopSoundPayload read = StopSoundPayload.read(buffer);
		assertEquals("record", read.source);
		assertEquals("minecraft:records.cat", read.sound);
		assertThrows(RuntimeException.class, () -> StopSoundPayload.read(new PacketBuffer(Unpooled.buffer().writeByte(1))));
	}
}
